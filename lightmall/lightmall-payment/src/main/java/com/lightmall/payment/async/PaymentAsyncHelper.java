package com.lightmall.payment.async;

import com.lightmall.common.result.Result;
import com.lightmall.payment.feign.OrderFeignClient;
import com.lightmall.payment.model.entity.TPayment;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

/** 支付异步通知助手 - 避免自调用 @Async 失效 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentAsyncHelper {

    private final OrderFeignClient orderFeignClient;

    /** 异步通知订单支付成功 */
    @Async("paymentAsyncExecutor")
    public void notifyOrderPaySuccess(TPayment payment) {
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("orderNo", payment.getOrderNo());
            body.put("payMethod", payment.getPayMethod());
            body.put("tradeNo", payment.getTradeNo());
            body.put("payTime", LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
            Result<Void> r = orderFeignClient.notifyPaySuccess(payment.getOrderNo(), body);
            log.info("[PAYMENT-ASYNC] 通知订单支付成功 orderNo={} result={}", payment.getOrderNo(), r.getCode());
        } catch (Exception e) {
            log.error("[PAYMENT-ASYNC] 通知订单支付成功失败 orderNo={}", payment.getOrderNo(), e);
        }
    }

    /** 异步通知订单退款 */
    @Async("paymentAsyncExecutor")
    public void notifyOrderRefund(String orderNo, String refundNo) {
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("orderNo", orderNo);
            body.put("refundNo", refundNo);
            Result<Void> r = orderFeignClient.notifyRefund(orderNo, body);
            log.info("[PAYMENT-ASYNC] 通知订单退款 orderNo={} result={}", orderNo, r.getCode());
        } catch (Exception e) {
            log.error("[PAYMENT-ASYNC] 通知订单退款失败 orderNo={}", orderNo, e);
        }
    }
}
