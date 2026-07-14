package com.lightmall.payment.service;

import com.lightmall.payment.model.dto.PaymentCreateDTO;
import com.lightmall.payment.model.vo.PaymentCreateVO;

/** 支付创建服务 */
public interface PaymentCreateService {
    PaymentCreateVO create(Long userId, PaymentCreateDTO dto);
}
