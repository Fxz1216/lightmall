package com.lightmall.payment.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.lightmall.common.exception.BizException;
import com.lightmall.common.id.SnowflakeIdWorker;
import com.lightmall.payment.async.PaymentAsyncHelper;
import com.lightmall.payment.mapper.TPaymentMapper;
import com.lightmall.payment.model.entity.TPayment;
import com.lightmall.payment.service.PaymentMockService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/** 模拟支付服务实现 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentMockServiceImpl implements PaymentMockService {

    private final TPaymentMapper paymentMapper;
    private final SnowflakeIdWorker snowflakeIdWorker;
    private final PaymentAsyncHelper asyncHelper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void mockPay(String paymentNo) {
        // 1. 查支付流水
        TPayment payment = paymentMapper.selectOne(new LambdaQueryWrapper<TPayment>()
                .eq(TPayment::getPaymentNo, paymentNo));
        if (payment == null) {
            throw new BizException(2001, "支付流水不存在");
        }
        if (payment.getStatus() != 0) {
            throw new BizException(2002, "支付流水状态异常,当前状态: " + payment.getStatus());
        }

        // 2. 生成模拟第三方交易号
        String tradeNo = payment.getPayMethod() == 1
                ? "wx_" + snowflakeIdWorker.nextId()
                : "alipay_" + snowflakeIdWorker.nextId();

        // 3. 更新支付状态为成功
        paymentMapper.update(null, new LambdaUpdateWrapper<TPayment>()
                .eq(TPayment::getPaymentNo, paymentNo)
                .eq(TPayment::getStatus, 0)
                .set(TPayment::getStatus, 1)
                .set(TPayment::getTradeNo, tradeNo)
                .set(TPayment::getCallbackTime, LocalDateTime.now())
                .set(TPayment::getCallbackData, "{\"mock\":true,\"channel\":\"" + (payment.getPayMethod() == 1 ? "wechat" : "alipay") + "\"}"));

        log.info("[PAYMENT] 模拟支付成功 paymentNo={} orderNo={} tradeNo={}", paymentNo, payment.getOrderNo(), tradeNo);

        // 4. 异步通知订单支付成功
        TPayment updated = new TPayment();
        updated.setOrderNo(payment.getOrderNo());
        updated.setPayMethod(payment.getPayMethod());
        updated.setTradeNo(tradeNo);
        asyncHelper.notifyOrderPaySuccess(updated);
    }
}
