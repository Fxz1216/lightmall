package com.lightmall.payment.service;

import com.lightmall.payment.model.vo.PaymentStatusVO;

/** 支付查询服务 */
public interface PaymentQueryService {
    PaymentStatusVO getStatus(String paymentNo);
    PaymentStatusVO getByOrderNo(String orderNo);
}
