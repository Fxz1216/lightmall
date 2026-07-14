package com.lightmall.seckill.handler;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.lightmall.common.id.SnowflakeIdWorker;
import com.lightmall.common.redis.RedisConstants;
import com.lightmall.common.redis.RedisService;
import com.lightmall.seckill.event.SeckillSuccessEvent;
import com.lightmall.seckill.feign.OrderFeignClient;
import com.lightmall.seckill.mapper.SeckillOrderTaskMapper;
import com.lightmall.seckill.mapper.SeckillProductMapper;
import com.lightmall.seckill.model.entity.SeckillOrderTask;
import com.lightmall.seckill.model.entity.SeckillProduct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * 秒杀订单异步事件监听器
 *
 * <p>Lua 扣减成功后,异步调 order-service 建单。
 * 失败兜底: 写入本地消息表 seckill_order_task,定时重试 3 次,终态回滚 Redis 库存。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SeckillOrderListener {

    private final OrderFeignClient orderFeignClient;
    private final RedisService redisService;
    private final SeckillOrderTaskMapper taskMapper;
    private final SeckillProductMapper productMapper;
    private final SnowflakeIdWorker snowflakeIdWorker;

    @Async("seckillOrderExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void handleSeckillSuccess(SeckillSuccessEvent event) {
        log.info("[SECKILL-ASYNC] 收到秒杀成功事件 orderNo={}", event.getOrderNo());
        try {
            // 1. 构造建单请求
            Map<String, Object> body = new HashMap<>();
            body.put("orderNo", event.getOrderNo());
            body.put("seckillId", event.getSeckillId());
            body.put("skuId", event.getSkuId());
            body.put("userId", event.getUserId());
            body.put("quantity", event.getQuantity());
            body.put("seckillPrice", event.getSeckillPrice());
            body.put("source", "SECKILL");

            // 2. Feign 调 order-service 建单
            try {
                orderFeignClient.submitSeckillOrder(body);
                // 成功: 更新 Redis 占位为 SUCCESS
                redisService.set(RedisConstants.SECKILL_PENDING + event.getOrderNo(),
                        "SUCCESS", 600L, TimeUnit.SECONDS);
                // 写用户秒杀记录(24h Set)
                redisService.sAdd(RedisConstants.SECKILL_USER + event.getSeckillId() + ":" + event.getUserId(),
                        event.getOrderNo());
                log.info("[SECKILL-ASYNC] 异步建单成功 orderNo={}", event.getOrderNo());
            } catch (Exception feignEx) {
                log.warn("[SECKILL-ASYNC] 异步建单失败 orderNo={} err={}", event.getOrderNo(), feignEx.getMessage());
                // 失败: 写入本地消息表
                saveTask(event, feignEx.getMessage());
            }
        } catch (Exception e) {
            log.error("[SECKILL-ASYNC] 处理事件异常 orderNo={}", event.getOrderNo(), e);
            saveTask(event, e.getMessage());
        }
    }

    /** 写入本地消息表,等待定时重试 */
    private void saveTask(SeckillSuccessEvent event, String errorMsg) {
        SeckillOrderTask task = new SeckillOrderTask();
        task.setOrderNo(event.getOrderNo());
        task.setSeckillId(event.getSeckillId());
        task.setSkuId(event.getSkuId());
        task.setUserId(event.getUserId());
        task.setQuantity(event.getQuantity());
        task.setSeckillPrice(event.getSeckillPrice());
        task.setAddressId(event.getAddressId());
        task.setRetryCount(0);
        task.setStatus("PENDING");
        task.setNextRetryTime(LocalDateTime.now().plusSeconds(30));
        task.setErrorMsg(errorMsg != null && errorMsg.length() > 500 ? errorMsg.substring(0, 500) : errorMsg);
        taskMapper.insert(task);
        log.info("[SECKILL-MSG] 消息表记录 orderNo={}", event.getOrderNo());
    }

    /** 定时重试: 每30秒扫描 PENDING 任务 */
    @Scheduled(fixedDelay = 30000)
    public void retryFailedTasks() {
        List<SeckillOrderTask> tasks = taskMapper.selectList(
                new LambdaQueryWrapper<SeckillOrderTask>()
                        .eq(SeckillOrderTask::getStatus, "PENDING")
                        .le(SeckillOrderTask::getNextRetryTime, LocalDateTime.now())
                        .lt(SeckillOrderTask::getRetryCount, 3)
                        .last("LIMIT 50"));
        for (SeckillOrderTask t : tasks) {
            log.info("[SECKILL-RETRY] 重试建单 orderNo={} retryCount={}", t.getOrderNo(), t.getRetryCount());
            try {
                Map<String, Object> body = new HashMap<>();
                body.put("orderNo", t.getOrderNo());
                body.put("skuId", t.getSkuId());
                body.put("seckillPrice", t.getSeckillPrice());
                body.put("quantity", t.getQuantity());
                body.put("userId", t.getUserId());
                body.put("source", "SECKILL_RETRY");
                orderFeignClient.submitSeckillOrder(body);
                // 成功
                updateTaskStatus(t, "SUCCESS", null);
                redisService.set(RedisConstants.SECKILL_PENDING + t.getOrderNo(), "SUCCESS", 600, TimeUnit.SECONDS);
            } catch (Exception e) {
                int newCount = (t.getRetryCount() == null ? 0 : t.getRetryCount()) + 1;
                if (newCount >= 3) {
                    // 3 次重试全部失败: 回滚 Redis 库存
                    rollbackStock(t);
                    updateTaskStatus(t, "FAILED", e.getMessage());
                    redisService.set(RedisConstants.SECKILL_PENDING + t.getOrderNo(), "FAILED", 600, TimeUnit.SECONDS);
                    log.error("[SECKILL-RETRY] 重试3次全部失败,已回滚库存 orderNo={}", t.getOrderNo());
                } else {
                    updateTaskStatus(t, "PENDING", e.getMessage());
                    log.warn("[SECKILL-RETRY] 第{}次重试失败 orderNo={}", newCount, t.getOrderNo());
                }
            }
        }
    }

    /** 回滚 Redis 库存 */
    private void rollbackStock(SeckillOrderTask t) {
        String stockKey = RedisConstants.SECKILL_STOCK + t.getSeckillId() + ":" + t.getSkuId();
        String orderKey = RedisConstants.SECKILL_ORDER + t.getSkuId() + ":" + t.getUserId();
        redisService.increment(stockKey, t.getQuantity());
        redisService.delete(orderKey);
        log.info("[SECKILL-ROLLBACK] 回滚库存 seckillId={} skuId={} qty={}", t.getSeckillId(), t.getSkuId(), t.getQuantity());
    }

    private void updateTaskStatus(SeckillOrderTask t, String status, String errorMsg) {
        taskMapper.update(null, new LambdaUpdateWrapper<SeckillOrderTask>()
                .eq(SeckillOrderTask::getId, t.getId())
                .set(SeckillOrderTask::getStatus, status)
                .set(SeckillOrderTask::getRetryCount, status.equals("PENDING") ? (t.getRetryCount() + 1) : t.getRetryCount())
                .set(SeckillOrderTask::getNextRetryTime, LocalDateTime.now().plusSeconds(30))
                .set(errorMsg != null, SeckillOrderTask::getErrorMsg, errorMsg));
    }
}
