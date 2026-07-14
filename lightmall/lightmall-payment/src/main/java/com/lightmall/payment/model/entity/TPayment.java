package com.lightmall.payment.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.lightmall.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/** 支付流水表 t_payment */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_payment")
public class TPayment extends BaseEntity {
    @TableId(type = IdType.INPUT)
    private Long id;
    private String paymentNo;
    private Long orderId;
    private String orderNo;
    private Long userId;
    private Integer amount;
    private Integer payMethod;
    private Integer status;          // 0待支付 1成功 2失败 3已退款
    private String tradeNo;
    private LocalDateTime callbackTime;
    private String callbackData;
}
