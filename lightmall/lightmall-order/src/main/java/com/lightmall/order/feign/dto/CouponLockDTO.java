package com.lightmall.order.feign.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 优惠券锁定/释放 DTO(Feign 契约)
 *
 * <p>下单成功时调用 /coupon/lock 锁定券(防被其他订单使用);订单取消时调用
 * /coupon/unlock 释放券。lock 与 unlock 复用同一 DTO。</p>
 */
@Data
public class CouponLockDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 用户券 ID(lock 时必填;unlock 时可为空,由 coupon 服务按 orderNo 释放) */
    private Long userCouponId;

    /** 关联订单号 */
    @NotBlank(message = "orderNo 不能为空")
    private String orderNo;
}
