package com.lightmall.order.service.impl;

import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/**
 * 订单创建后异步处理
 *
 * <p>下单主流程完成后,异步执行副作用操作(发站内信、加积分等),不阻塞下单响应。
 * 通过独立 Bean 调用保证 {@code @Async} 代理生效。</p>
 *
 * <p>当前简化为日志输出,实际项目应调用 user-service / message-service。</p>
 */
@Slf4j
@Service
public class OrderAsyncHelper {

    /**
     * 订单创建后置处理
     *
     * @param orderNo   订单号
     * @param userId    用户 ID
     * @param payAmount 实付金额(分)
     */
    @Async("orderAsyncExecutor")
    public void onOrderCreated(String orderNo, Long userId, Integer payAmount) {
        log.info("[异步] 订单创建后置处理开始 orderNo={} userId={} payAmount={}", orderNo, userId, payAmount);

        // 1. 发站内信(简化为日志)
        log.info("[站内信] -> 用户{}:您的订单 {} 已创建,待支付金额 {} 分,请在 30 分钟内完成支付",
                userId, orderNo, payAmount);

        // 2. 加积分(简化为日志,实际应调 user-service;积分一般在支付后生效)
        int expectPoints = payAmount / 100;
        log.info("[积分] 订单 {} 预计加积分 {} 分(支付完成后生效)", orderNo, expectPoints);

        log.info("[异步] 订单创建后置处理完成 orderNo={}", orderNo);
    }
}
