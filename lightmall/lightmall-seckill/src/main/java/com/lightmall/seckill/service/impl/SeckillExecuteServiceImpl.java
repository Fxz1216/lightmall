package com.lightmall.seckill.service.impl;

import com.alibaba.csp.sentinel.annotation.SentinelResource;
import com.lightmall.common.exception.BizException;
import com.lightmall.common.id.SnowflakeIdWorker;
import com.lightmall.common.redis.RedisConstants;
import com.lightmall.common.redis.RedisService;
import com.lightmall.seckill.event.SeckillSuccessEvent;
import com.lightmall.seckill.model.dto.SeckillExecuteDTO;
import com.lightmall.seckill.model.entity.SeckillProduct;
import com.lightmall.seckill.model.vo.SeckillResultVO;
import com.lightmall.seckill.service.SeckillExecuteService;
import com.lightmall.seckill.service.SeckillPathService;
import com.lightmall.seckill.service.SeckillProductService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.scripting.support.ResourceScriptSource;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 秒杀执行服务实现 - 三重门削峰核心
 *
 * <p>第1重: Sentinel @SentinelResource QPS 限流</p>
 * <p>第2重: Redisson tryLock 非阻塞排队</p>
 * <p>第3重: Redis Lua 原子扣库存 + 防重</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SeckillExecuteServiceImpl implements SeckillExecuteService {

    private final SeckillPathService pathService;
    private final SeckillProductService productService;
    private final SnowflakeIdWorker snowflakeIdWorker;
    private final RedisService redisService;
    private final RedissonClient redissonClient;
    private final ApplicationEventPublisher eventPublisher;
    private final StringRedisTemplate stringRedisTemplate;

    @Value("${lightmall.seckill.pending-ttl:600}")
    private Long pendingTtl;

    private DefaultRedisScript<Long> seckillScript;

    @PostConstruct
    public void init() {
        seckillScript = new DefaultRedisScript<>();
        seckillScript.setScriptSource(new ResourceScriptSource(new ClassPathResource("lua/seckill_deduct.lua")));
        seckillScript.setResultType(Long.class);
    }

    @Override
    @SentinelResource(value = "seckillExecute", blockHandler = "executeBlock", fallback = "executeFallback",
            exceptionsToIgnore = {BizException.class})
    public SeckillResultVO execute(SeckillExecuteDTO dto, Long userId) {
        // 0. pathKey 校验
        pathService.verify(dto.getSeckillId(), dto.getPathKey(), userId);

        // 1. 查秒杀商品 + 活动时间校验
        SeckillProduct product = productService.getById(dto.getSeckillId());
        if (product == null) throw new BizException(1004, "秒杀商品不存在");
        // 简化:假设活动时间由 session 控制,这里只校验状态
        if (product.getStatus() != 1) throw new BizException(1003, "秒杀活动未开始或已结束");

        // 2. 限购校验
        if (dto.getQuantity() > product.getLimitPerUser()) {
            throw new BizException(1005, "超过限购数量,每人限购 " + product.getLimitPerUser() + " 件");
        }

        // 3. 第2重: Redisson tryLock 非阻塞排队
        String lockKey = RedisConstants.LOCK_STOCK + product.getSkuId();
        RLock lock = redissonClient.getLock(lockKey);
        boolean locked;
        try {
            locked = lock.tryLock(0, 10, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BizException(429, "排队人数过多,请重试");
        }
        if (!locked) {
            throw new BizException(429, "排队人数过多,请重试");
        }

        try {
            // 4. 第3重: Lua 原子扣库存 + 防重
            String stockKey = RedisConstants.SECKILL_STOCK + dto.getSeckillId() + ":" + product.getSkuId();
            String orderKey = RedisConstants.SECKILL_ORDER + product.getSkuId() + ":" + userId;
            Long result = stringRedisTemplate.execute(seckillScript,
                    List.of(stockKey, orderKey),
                    String.valueOf(dto.getQuantity()),
                    String.valueOf(RedisConstants.TTL_SECKILL_USER));

            if (result == null || result == -3) {
                throw new BizException(1003, "秒杀库存未预热,请稍后");
            }
            if (result == -1) {
                throw new BizException(1007, "秒杀已售罄");
            }
            if (result == -2) {
                throw new BizException(1006, "重复下单,请勿重复提交");
            }

            // 5. 扣减成功: 生成订单号 + Redis 占位
            String orderNo = "SK" + System.currentTimeMillis() + String.format("%04d", snowflakeIdWorker.nextId() % 10000);
            String pendingKey = RedisConstants.SECKILL_PENDING + orderNo;
            redisService.set(pendingKey, "WAITING", pendingTtl, TimeUnit.SECONDS);

            // 6. 发布异步事件建单
            eventPublisher.publishEvent(new SeckillSuccessEvent(
                    this, dto.getSeckillId(), product.getSkuId(), userId,
                    dto.getQuantity(), product.getSeckillPrice(), orderNo, dto.getAddressId()));

            log.info("[SECKILL] 秒杀成功 userId={} seckillId={} orderNo={}", userId, dto.getSeckillId(), orderNo);
            return SeckillResultVO.builder()
                    .orderNo(orderNo)
                    .status("WAIT_PAY")
                    .message("抢购成功,请在15分钟内支付")
                    .build();
        } finally {
            if (lock.isHeldByCurrentThread()) lock.unlock();
        }
    }

    @Override
    public SeckillResultVO getResult(String orderNo, Long userId) {
        String pendingKey = RedisConstants.SECKILL_PENDING + orderNo;
        String status = redisService.get(pendingKey);
        if (status == null) {
            return SeckillResultVO.builder()
                    .orderNo(orderNo)
                    .status("UNKNOWN")
                    .message("订单不存在或已超时")
                    .build();
        }
        String msg = switch (status) {
            case "WAITING" -> "订单生成中,请稍候";
            case "SUCCESS" -> "订单创建成功";
            case "FAILED" -> "订单创建失败,已回滚库存";
            default -> "未知状态";
        };
        return SeckillResultVO.builder()
                .orderNo(orderNo)
                .status(status)
                .message(msg)
                .build();
    }

    /** Sentinel 限流兜底 */
    public SeckillResultVO executeBlock(SeckillExecuteDTO dto, Long userId, com.alibaba.csp.sentinel.slots.block.BlockException ex) {
        log.warn("[SECKILL] Sentinel 限流 userId={}", userId);
        return SeckillResultVO.builder()
                .orderNo(null)
                .status("BLOCKED")
                .message("活动火爆,请稍后再试")
                .build();
    }

    /** Sentinel 降级兜底 */
    public SeckillResultVO executeFallback(SeckillExecuteDTO dto, Long userId, Throwable e) {
        log.error("[SECKILL] 降级 userId={}", userId, e);
        return SeckillResultVO.builder()
                .orderNo(null)
                .status("FALLBACK")
                .message("系统繁忙,请稍后再试")
                .build();
    }
}
