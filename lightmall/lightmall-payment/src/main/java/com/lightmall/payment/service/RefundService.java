package com.lightmall.payment.service;

import com.lightmall.payment.model.dto.RefundApplyDTO;
import com.lightmall.payment.model.vo.RefundStatusVO;

/** 退款服务 */
public interface RefundService {
    /** 申请退款 */
    String apply(Long userId, RefundApplyDTO dto);
    /** 退款审批通过(模拟自动通过) */
    void approve(String refundNo);
    /** 查询退款状态 */
    RefundStatusVO getStatus(String refundNo);
}
