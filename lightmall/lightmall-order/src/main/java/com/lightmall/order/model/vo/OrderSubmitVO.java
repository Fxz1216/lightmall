package com.lightmall.order.model.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 提交订单响应 VO
 *
 * <p>对应接口:POST /order/submit 响应。
 * expireTime 为订单待支付截止时间(创建时间 + 30 分钟),超时自动关单。</p>
 */
@Data
public class OrderSubmitVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 订单号(展示用) */
    private String orderNo;

    /** 实付金额(分) */
    private Integer payAmount;

    /** 支付截止时间(超时自动关单) */
    private LocalDateTime expireTime;
}
