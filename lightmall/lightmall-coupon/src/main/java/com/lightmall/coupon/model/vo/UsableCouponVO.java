package com.lightmall.coupon.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 下单可用优惠券响应 VO - 对应接口文档 7.4 可用优惠券
 *
 * <p>discountAmount 为根据当前下单金额实时计算出的优惠金额(分),前端可据此直接展示最优券。</p>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UsableCouponVO {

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
