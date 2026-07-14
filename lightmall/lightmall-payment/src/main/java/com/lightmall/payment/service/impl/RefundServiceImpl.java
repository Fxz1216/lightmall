package com.lightmall.payment.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.lightmall.common.exception.BizException;
import com.lightmall.common.id.SnowflakeIdWorker;
import com.lightmall.payment.async.PaymentAsyncHelper;
import com.lightmall.payment.mapper.TPaymentMapper;
import com.lightmall.payment.mapper.TRefundMapper;
import com.lightmall.payment.model.dto.RefundApplyDTO;
import com.lightmall.payment.model.entity.TPayment;
import com.lightmall.payment.model.entity.TRefund;
import com.lightmall.payment.model.vo.RefundStatusVO;
import com.lightmall.payment.service.RefundService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/** 退款服务实现 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RefundServiceImpl implements RefundService {

    private final TPaymentMapper paymentMapper;
    private final TRefundMapper refundMapper;
    private final SnowflakeIdWorker snowflakeIdWorker;
    private final PaymentAsyncHelper asyncHelper;

    private static final String[] STATUS_TEXT = {"待处理", "退款中", "已退款", "已拒绝"};

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String apply(Long userId, RefundApplyDTO dto) {
        // 1. 查已支付流水
        TPayment payment = paymentMapper.selectOne(new LambdaQueryWrapper<TPayment>()
                .eq(TPayment::getOrderNo, dto.getOrderNo())
                .eq(TPayment::getStatus, 1)
                .last("LIMIT 1"));
        if (payment == null) {
            throw new BizException(2003, "未找到已支付的订单流水,无法退款");
        }

        // 2. 创建退款记录
        String refundNo = "RF" + System.currentTimeMillis() + (int)(Math.random() * 10000);
        TRefund refund = new TRefund();
        refund.setRefundNo(refundNo);
        refund.setPaymentId(payment.getId());
        refund.setOrderId(payment.getOrderId());
        refund.setOrderNo(payment.getOrderNo());
        refund.setUserId(userId);
        refund.setRefundAmount(payment.getAmount());
        refund.setRefundReason(dto.getReason());
        refund.setStatus(0);
        refund.setApplyTime(LocalDateTime.now());
        refundMapper.insert(refund);

        log.info("[REFUND] 退款申请 refundNo={} orderNo={} amount={}", refundNo, dto.getOrderNo(), payment.getAmount());
        return refundNo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void approve(String refundNo) {
        // 1. 查退款记录
        TRefund refund = refundMapper.selectOne(new LambdaQueryWrapper<TRefund>()
                .eq(TRefund::getRefundNo, refundNo));
        if (refund == null) throw new BizException(2004, "退款记录不存在");
        if (refund.getStatus() != 0) throw new BizException(2005, "退款记录状态异常");

        // 2. 更新退款状态为已退款
        refundMapper.update(null, new LambdaUpdateWrapper<TRefund>()
                .eq(TRefund::getRefundNo, refundNo)
                .set(TRefund::getStatus, 2)
                .set(TRefund::getFinishTime, LocalDateTime.now()));

        // 3. 更新支付流水为已退款
        paymentMapper.update(null, new LambdaUpdateWrapper<TPayment>()
                .eq(TPayment::getId, refund.getPaymentId())
                .set(TPayment::getStatus, 3));

        log.info("[REFUND] 退款审批通过 refundNo={} orderNo={}", refundNo, refund.getOrderNo());

        // 4. 异步通知订单退款
        asyncHelper.notifyOrderRefund(refund.getOrderNo(), refundNo);
    }

    @Override
    public RefundStatusVO getStatus(String refundNo) {
        TRefund refund = refundMapper.selectOne(new LambdaQueryWrapper<TRefund>()
                .eq(TRefund::getRefundNo, refundNo));
        if (refund == null) throw new BizException(2004, "退款记录不存在");
        int s = refund.getStatus() == null ? 0 : refund.getStatus();
        return RefundStatusVO.builder()
                .refundNo(refund.getRefundNo())
                .status(s)
                .statusText(s >= 0 && s < STATUS_TEXT.length ? STATUS_TEXT[s] : "未知")
                .refundAmount(refund.getRefundAmount())
                .refundReason(refund.getRefundReason())
                .applyTime(refund.getApplyTime())
                .finishTime(refund.getFinishTime())
                .build();
    }
}
