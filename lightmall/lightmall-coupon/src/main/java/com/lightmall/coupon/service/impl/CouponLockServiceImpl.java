package com.lightmall.coupon.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.lightmall.common.exception.BizException;
import com.lightmall.common.result.ResultCode;
import com.lightmall.coupon.constant.CouponConstants;
import com.lightmall.coupon.mapper.UserCouponMapper;
import com.lightmall.coupon.model.entity.UserCoupon;
import com.lightmall.coupon.service.CouponLockService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 优惠券锁定/释放/核销服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CouponLockServiceImpl implements CouponLockService {

    private final UserCouponMapper userCouponMapper;

    /** 锁定券自动释放阈值(分钟) */
    @Value("${lightmall.coupon.lock-release-minutes:30}")
    private int lockReleaseMinutes;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void lock(Long userCouponId, Long orderId) {
        UserCoupon uc = userCouponMapper.selectById(userCouponId);
        if (uc == null) {
            throw new BizException(ResultCode.NOT_FOUND, "优惠券不存在");
        }
        if (!Integer.valueOf(CouponConstants.USER_COUPON_UNUSED).equals(uc.getStatus())) {
            throw new BizException(ResultCode.COUPON_LOCKED, "优惠券当前状态不可锁定");
        }
        userCouponMapper.update(null, new LambdaUpdateWrapper<UserCoupon>()
                .eq(UserCoupon::getId, userCouponId)
                .eq(UserCoupon::getStatus, CouponConstants.USER_COUPON_UNUSED)
                .set(UserCoupon::getStatus, CouponConstants.USER_COUPON_LOCKED)
                .set(UserCoupon::getOrderId, orderId)
                .set(UserCoupon::getLockTime, LocalDateTime.now()));
        log.info("[Lock] 锁定优惠券 userCouponId={} orderId={}", userCouponId, orderId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void unlock(Long userCouponId) {
        userCouponMapper.update(null, new LambdaUpdateWrapper<UserCoupon>()
                .eq(UserCoupon::getId, userCouponId)
                .eq(UserCoupon::getStatus, CouponConstants.USER_COUPON_LOCKED)
                .set(UserCoupon::getStatus, CouponConstants.USER_COUPON_UNUSED)
                .set(UserCoupon::getOrderId, null)
                .set(UserCoupon::getLockTime, null));
        log.info("[Unlock] 释放优惠券 userCouponId={}", userCouponId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void use(Long userCouponId, Long orderId) {
        UserCoupon uc = userCouponMapper.selectById(userCouponId);
        if (uc == null) {
            throw new BizException(ResultCode.NOT_FOUND, "优惠券不存在");
        }
        // 兼容锁定态核销(支付成功)与直接未用态核销
        if (!Integer.valueOf(CouponConstants.USER_COUPON_LOCKED).equals(uc.getStatus())
                && !Integer.valueOf(CouponConstants.USER_COUPON_UNUSED).equals(uc.getStatus())) {
            throw new BizException(ResultCode.COUPON_LOCKED, "优惠券当前状态不可核销");
        }
        if (uc.getOrderId() != null && !uc.getOrderId().equals(orderId)) {
            throw new BizException(ResultCode.CONFLICT, "优惠券归属订单不一致");
        }
        userCouponMapper.update(null, new LambdaUpdateWrapper<UserCoupon>()
                .eq(UserCoupon::getId, userCouponId)
                .set(UserCoupon::getStatus, CouponConstants.USER_COUPON_USED)
                .set(UserCoupon::getOrderId, orderId)
                .set(UserCoupon::getUseTime, LocalDateTime.now()));
        log.info("[Use] 核销优惠券 userCouponId={} orderId={}", userCouponId, orderId);
    }

    /**
     * 定时扫描锁定超时的券自动释放
     *
     * <p>每分钟执行一次:lock_time 早于 now - lockReleaseMinutes 的锁定券回退为未使用。</p>
     */
    @Scheduled(cron = "0 * * * * ?")
    public void autoReleaseExpiredLocks() {
        LocalDateTime threshold = LocalDateTime.now().minusMinutes(lockReleaseMinutes);
        List<UserCoupon> expired = userCouponMapper.selectList(
                new LambdaQueryWrapper<UserCoupon>()
                        .eq(UserCoupon::getStatus, CouponConstants.USER_COUPON_LOCKED)
                        .lt(UserCoupon::getLockTime, threshold));
        if (expired.isEmpty()) {
            return;
        }
        for (UserCoupon uc : expired) {
            userCouponMapper.update(null, new LambdaUpdateWrapper<UserCoupon>()
                    .eq(UserCoupon::getId, uc.getId())
                    .eq(UserCoupon::getStatus, CouponConstants.USER_COUPON_LOCKED)
                    .set(UserCoupon::getStatus, CouponConstants.USER_COUPON_UNUSED)
                    .set(UserCoupon::getOrderId, null)
                    .set(UserCoupon::getLockTime, null));
            log.warn("[AutoRelease] 锁定超时自动释放 userCouponId={} lockTime={}",
                    uc.getId(), uc.getLockTime());
        }
        log.info("[AutoRelease] 本轮释放锁定券 {} 张", expired.size());
    }
}
