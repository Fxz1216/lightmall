package com.lightmall.payment.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.lightmall.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/** 退款流水表 t_refund */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_refund")
public class TRefund extends BaseEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String refundNo;
    private Long paymentId;
    private Long orderId;
    private String orderNo;
    private Long userId;
    private Integer refundAmount;
    private String refundReason;
    private Integer status;          // 0待处理 1退款中 2已退款 3已拒绝
    private LocalDateTime applyTime;
    private LocalDateTime finishTime;
}
