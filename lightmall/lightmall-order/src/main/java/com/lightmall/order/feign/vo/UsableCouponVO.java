package com.lightmall.order.feign.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 下单可用优惠券 VO(Feign 契约)
 *
 * <p>对齐 coupon-service 的 UsableCouponVO,用于 Feign 反序列化。
 * discountAmount 为 coupon-service 根据下单金额实时计算出的优惠金额(分)。</p>
 *
 * <p>接口:GET /coupon/usable?amount=xxx</p>
 */
@Data
public class UsableCouponVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 用户券 ID */
    private Long userCouponId;

    /** 模板名称 */
    private String templateName;

    /** 类型:1-满减券,2-折扣券,3-直减券 */
    private Integer type;

    /** 优惠金额(分)或折扣率 */
    private Integer discountValue;

    /** 使用门槛(分) */
    private Integer thresholdAmount;

    /** 计算后的优惠金额(分) */
    private Integer discountAmount;

    /** 优惠描述(如"满100减20") */
    private String discountDesc;
}
