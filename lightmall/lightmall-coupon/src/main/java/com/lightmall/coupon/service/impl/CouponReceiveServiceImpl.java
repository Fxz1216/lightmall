package com.lightmall.coupon.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.lightmall.common.exception.BizException;
import com.lightmall.common.id.SnowflakeIdWorker;
import com.lightmall.common.redis.RedisConstants;
import com.lightmall.common.redis.RedisService;
import com.lightmall.common.result.ResultCode;
import com.lightmall.coupon.constant.CouponConstants;
import com.lightmall.coupon.mapper.CouponTemplateMapper;
import com.lightmall.coupon.mapper.UserCouponMapper;
import com.lightmall.coupon.model.entity.CouponTemplate;
import com.lightmall.coupon.model.entity.UserCoupon;
import com.lightmall.coupon.service.CouponReceiveService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.concurrent.TimeUnit;

/**
 * 优惠券领取服务实现
 *
 * <p>采用「Redis Lua 原子扣减 + Redisson 用户级锁」双保险防超发:
 * <ol>
 *   <li>Redisson 锁 lm:lock:coupon:{templateId}:{userId}:防止同一用户并发刷券绕过 per_limit 校验</li>
 *   <li>Redis Lua 脚本原子扣减 lm:coupon:stock:{templateId}:防止库存超卖</li>
 *   <li>Lua 扣减成功后若 DB 落库失败,手动 INCR 回滚 Redis 库存</li>
 * </ol>
 * </p>
 *
 * <p>事务说明:{@link #receive} 标注 {@code @Transactional},DB 操作(insert user_coupon +
 * update template.used_quantity)在同一事务内,任一失败整体回滚;Redis 扣减不在 DB 事务内,
 * 故 catch 块手动恢复库存。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CouponReceiveServiceImpl implements CouponReceiveService {

    private final CouponTemplateMapper couponTemplateMapper;
    private final UserCouponMapper userCouponMapper;
    private final RedisService redisService;
    private final StringRedisTemplate stringRedisTemplate;
    private final SnowflakeIdWorker snowflakeIdWorker;
    private final RedissonClient redissonClient;

    /** Lua 库存扣减脚本(Bean 名 couponDeductScript) */
    private final DefaultRedisScript<Long> couponDeductScript;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void receive(Long userId, Long templateId) {
        // a. 校验模板状态/有效期
        CouponTemplate template = couponTemplateMapper.selectById(templateId);
        if (template == null || !Integer.valueOf(CouponConstants.TEMPLATE_STATUS_ENABLE).equals(template.getStatus())) {
            throw new BizException(ResultCode.COUPON_NOT_AVAILABLE, "优惠券不存在或已下架");
        }
        LocalDateTime now = LocalDateTime.now();
        if (template.getStartTime() != null && now.isBefore(template.getStartTime())) {
            throw new BizException(ResultCode.COUPON_NOT_AVAILABLE, "优惠券活动尚未开始");
        }
        if (template.getEndTime() != null && now.isAfter(template.getEndTime())) {
            throw new BizException(ResultCode.COUPON_EXPIRED, "优惠券活动已结束");
        }

        // 用户级分布式锁,防止同一用户并发刷券绕过限领校验
        String lockKey = RedisConstants.LOCK_COUPON + templateId + ":" + userId;
        RLock lock = redissonClient.getLock(lockKey);
        boolean locked = false;
        try {
            locked = lock.tryLock(3, 10, TimeUnit.SECONDS);
            if (!locked) {
                throw new BizException(ResultCode.CONFLICT, "领券操作过于频繁,请稍后再试");
            }

            // b. 校验用户领取数量限制(per_limit)
            Long received = userCouponMapper.selectCount(
                    new LambdaQueryWrapper<UserCoupon>()
                            .eq(UserCoupon::getUserId, userId)
                            .eq(UserCoupon::getTemplateId, templateId));
            int perLimit = template.getPerLimit() == null ? 1 : template.getPerLimit();
            if (received != null && received >= perLimit) {
                throw new BizException(ResultCode.COUPON_LIMIT, "该优惠券已达领取上限");
            }

            // c. Redis Lua 原子扣减库存
            String stockKey = RedisConstants.COUPON_STOCK + templateId;
            Long result = stringRedisTemplate.execute(
                    couponDeductScript,
                    Collections.singletonList(stockKey));
            if (result == null) {
                throw new BizException(ResultCode.INTERNAL_ERROR, "库存扣减异常");
            }
            if (result == CouponConstants.LUA_STOCK_KEY_MISSING) {
                throw new BizException(ResultCode.COUPON_NOT_AVAILABLE, "优惠券库存未预热,请稍后再试");
            }
            if (result == CouponConstants.LUA_STOCK_INSUFFICIENT) {
                throw new BizException(ResultCode.COUPON_NOT_AVAILABLE, "优惠券已领完");
            }

            // d + e. 落库用户券 + 回写模板已领数(任一失败回滚 DB 并恢复 Redis 库存)
            try {
                UserCoupon uc = new UserCoupon();
                uc.setUserId(userId);
                uc.setTemplateId(template.getId());
                uc.setCouponCode(snowflakeIdWorker.nextIdStr());
                uc.setStatus(CouponConstants.USER_COUPON_UNUSED);
                int validDays = template.getValidDays() == null ? 30 : template.getValidDays();
                uc.setExpireTime(now.plusDays(validDays));
                userCouponMapper.insert(uc);

                couponTemplateMapper.update(null, new LambdaUpdateWrapper<CouponTemplate>()
                        .eq(CouponTemplate::getId, templateId)
                        .setSql("used_quantity = used_quantity + 1"));
                log.info("[Receive] 领券成功 userId={} templateId={} couponCode={}",
                        userId, templateId, uc.getCouponCode());
            } catch (Exception e) {
                // DB 落库失败:恢复 Redis 库存,事务由 @Transactional 回滚
                redisService.increment(stockKey);
                log.error("[Receive] 落库失败,已回滚库存 userId={} templateId={}", userId, templateId, e);
                throw new BizException(ResultCode.INTERNAL_ERROR, "领取失败,请稍后再试");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BizException(ResultCode.INTERNAL_ERROR, "领券被中断");
        } finally {
            if (locked && lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }
}
