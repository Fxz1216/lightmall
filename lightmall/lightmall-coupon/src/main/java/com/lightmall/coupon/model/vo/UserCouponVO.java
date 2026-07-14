package com.lightmall.coupon.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 用户优惠券响应 VO - 对应接口文档 7.3 我的优惠券
 *
 * <p>关联优惠券模板冗余展示字段(模板名、类型、优惠值、门槛),避免前端二次查询。</p>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserCouponVO {

    /** 用户券 ID */
    private Long id;

    /** 优惠券码 */
    private String couponCode;

    /** 状态:0-未使用,1-已使用,2-已过期,3-已锁定 */
    private Integer status;

    /** 模板 ID */
    private Long templateId;

    /** 模板名称 */
    private String templateName;

    /** 类型:1-满减券,2-折扣券,3-直减券 */
    private Integer type;

    /** 优惠金额(分)或折扣率 */
    private Integer discountValue;

    /** 使用门槛(分) */
    private Integer thresholdAmount;

    /** 优惠描述(如"满100减20"、"9折"、"直减10元") */
    private String discountDesc;

    /** 过期时间 */
    private LocalDateTime expireTime;

    /** 核销时间 */
    private LocalDateTime useTime;

    /** 创建(领取)时间 */
    private LocalDateTime createTime;
}
