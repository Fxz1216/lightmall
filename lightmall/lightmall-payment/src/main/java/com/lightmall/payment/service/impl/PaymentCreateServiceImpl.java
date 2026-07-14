package com.lightmall.payment.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lightmall.common.exception.BizException;
import com.lightmall.common.id.SnowflakeIdWorker;
import com.lightmall.common.result.Result;
import com.lightmall.payment.feign.OrderFeignClient;
import com.lightmall.payment.feign.vo.OrderAmountVO;
import com.lightmall.payment.mapper.TPaymentMapper;
import com.lightmall.payment.model.dto.PaymentCreateDTO;
import com.lightmall.payment.model.entity.TPayment;
import com.lightmall.payment.model.vo.PaymentCreateVO;
import com.lightmall.payment.service.PaymentCreateService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/** 支付创建服务实现 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentCreateServiceImpl implements PaymentCreateService {

    private final TPaymentMapper paymentMapper;
    private final SnowflakeIdWorker snowflakeIdWorker;
    private final OrderFeignClient orderFeignClient;

    @Value("${lightmall.payment.expire-seconds:1800}")
    private Long expireSeconds;

    @Override
    public PaymentCreateVO create(Long userId, PaymentCreateDTO dto) {
        // 1. 校验是否已有该订单的待支付流水
        TPayment exist = paymentMapper.selectOne(new LambdaQueryWrapper<TPayment>()
                .eq(TPayment::getOrderNo, dto.getOrderNo())
                .eq(TPayment::getStatus, 0)
                .last("LIMIT 1"));
        if (exist != null) {
            log.info("[PAYMENT] 复用 paymentNo={}", exist.getPaymentNo());
            return buildVO(exist, exist.getAmount());
        }

        // 2. Feign 调用 order-service 获取订单金额
        Integer amount = 0;
        try {
            Result<OrderAmountVO> result = orderFeignClient.getOrderAmount(dto.getOrderNo());
            if (result != null && result.getData() != null) {
                amount = result.getData().getPayAmount();
                if (amount == null) amount = 0;
            }
        } catch (Exception e) {
            log.error("[PAYMENT] Feign获取订单金额失败 orderNo={}", dto.getOrderNo(), e);
            // 兜底:从历史流水取
            TPayment hist = paymentMapper.selectOne(new LambdaQueryWrapper<TPayment>()
                    .eq(TPayment::getOrderNo, dto.getOrderNo())
                    .orderByDesc(TPayment::getCreateTime).last("LIMIT 1"));
            amount = hist != null && hist.getAmount() != null ? hist.getAmount() : 0;
        }

        // 3. 生成支付流水
        Long paymentId = snowflakeIdWorker.nextId();
        String paymentNo = "PAY" + System.currentTimeMillis() + (int)(Math.random() * 10000);
        TPayment payment = new TPayment();
        payment.setId(paymentId);
        payment.setPaymentNo(paymentNo);
        payment.setOrderNo(dto.getOrderNo());
        payment.setOrderId(0L);
        payment.setUserId(userId);
        payment.setAmount(amount);
        payment.setPayMethod(dto.getPayMethod());
        payment.setStatus(0);
        paymentMapper.insert(payment);

        log.info("[PAYMENT] 创建支付流水 paymentNo={} orderNo={} amount={}", paymentNo, dto.getOrderNo(), amount);
        return buildVO(payment, amount);
    }

    private PaymentCreateVO buildVO(TPayment payment, Integer amount) {
        return PaymentCreateVO.builder()
                .paymentNo(payment.getPaymentNo())
                .amount(amount)
                .expireTime(payment.getCreateTime().plusSeconds(expireSeconds))
                .build();
    }
}
