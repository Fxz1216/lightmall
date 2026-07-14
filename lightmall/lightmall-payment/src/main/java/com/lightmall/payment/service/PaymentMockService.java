package com.lightmall.payment.service;

/** 模拟支付服务 - 模拟用户点确认支付 */
public interface PaymentMockService {
    /** 模拟支付完成,触发回调 */
    void mockPay(String paymentNo);
}
