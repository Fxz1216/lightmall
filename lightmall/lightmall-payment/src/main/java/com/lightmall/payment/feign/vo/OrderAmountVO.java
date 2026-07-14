package com.lightmall.payment.feign.vo;

import lombok.Data;
import java.io.Serializable;
import java.math.BigDecimal;

/** 订单金额 VO — Feign 契约 */
@Data
public class OrderAmountVO implements Serializable {
    private static final long serialVersionUID = 1L;
    private String orderNo;
    private Integer payAmount;   // 实付金额(分)
    private Integer totalAmount; // 商品总额(分)
    private Integer status;      // 0:待支付 1:已支付
}
