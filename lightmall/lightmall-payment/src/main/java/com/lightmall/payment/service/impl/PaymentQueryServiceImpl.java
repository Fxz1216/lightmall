package com.lightmall.payment.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lightmall.common.exception.BizException;
import com.lightmall.payment.mapper.TPaymentMapper;
import com.lightmall.payment.model.entity.TPayment;
import com.lightmall.payment.model.vo.PaymentStatusVO;
import com.lightmall.payment.service.PaymentQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** 支付查询服务实现 */
@Service
@RequiredArgsConstructor
public class PaymentQueryServiceImpl implements PaymentQueryService {

    private final TPaymentMapper paymentMapper;

    private static final String[] STATUS_TEXT = {"待支付", "成功", "失败", "已退款"};

    @Override
    public PaymentStatusVO getStatus(String paymentNo) {
        TPayment p = paymentMapper.selectOne(new LambdaQueryWrapper<TPayment>()
                .eq(TPayment::getPaymentNo, paymentNo));
        if (p == null) throw new BizException(2001, "支付流水不存在");
        return toVO(p);
    }

    @Override
    public PaymentStatusVO getByOrderNo(String orderNo) {
        TPayment p = paymentMapper.selectOne(new LambdaQueryWrapper<TPayment>()
                .eq(TPayment::getOrderNo, orderNo)
                .orderByDesc(TPayment::getCreateTime)
                .last("LIMIT 1"));
        if (p == null) throw new BizException(2001, "该订单无支付记录");
        return toVO(p);
    }

    private PaymentStatusVO toVO(TPayment p) {
        int s = p.getStatus() == null ? 0 : p.getStatus();
        return PaymentStatusVO.builder()
                .paymentNo(p.getPaymentNo())
                .status(s)
                .statusText(s >= 0 && s < STATUS_TEXT.length ? STATUS_TEXT[s] : "未知")
                .amount(p.getAmount())
                .payMethod(p.getPayMethod())
                .tradeNo(p.getTradeNo())
                .callbackTime(p.getCallbackTime())
                .build();
    }
}
