package com.lightmall.coupon.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 优惠券模板响应 VO - 对应接口文档 7.1 领券中心
 *
 * <p>remaining = total_quantity - used_quantity,表示剩余可领取数量。</p>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CouponTemplateVO {

    /** 模板 ID */
    private Long id;

    /** 优惠券名称 */
    private String name;

    /** 类型:1-满减券,2-折扣券,3-直减券 */
    private Integer type;

    /** 优惠金额(分)或折扣率 */
    private Integer discountValue;

    /** 使用门槛(分) */
    private Integer thresholdAmount;

    /** 剩余可领取数量 */
    private Integer remaining;

    /** 每人限领数量 */
    private Integer perLimit;

    /** 有效天数 */
    private Integer validDays;

    /** 活动开始时间 */
    private LocalDateTime startTime;

    /** 活动结束时间 */
    private LocalDateTime endTime;

    /** 适用范围:1-全场,2-指定分类,3-指定商品 */
    private Integer scopeType;
}
