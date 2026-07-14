package com.lightmall.coupon.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.lightmall.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 优惠券模板实体 - 对应表结构设计文档 5.1 coupon_template 表
 *
 * <p>type 取值:1-满减券,2-折扣券,3-直减券;scope_type 取值:1-全场,2-指定分类,3-指定商品。</p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("coupon_template")
public class CouponTemplate extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 优惠券名称 */
    private String name;

    /** 类型:1-满减券,2-折扣券,3-直减券 */
    private Integer type;

    /** 优惠金额(满减/直减:单位分)或折扣率(折扣券:90 表示 9 折) */
    private Integer discountValue;

    /** 使用门槛(分),满减券满 threshold_amount 元可用 */
    private Integer thresholdAmount;

    /** 发放总量 */
    private Integer totalQuantity;

    /** 已领取数量 */
    private Integer usedQuantity;

    /** 每人限领数量 */
    private Integer perLimit;

    /** 有效天数(自领取起算) */
    private Integer validDays;

    /** 活动开始时间 */
    private LocalDateTime startTime;

    /** 活动结束时间 */
    private LocalDateTime endTime;

    /** 适用范围:1-全场,2-指定分类,3-指定商品 */
    private Integer scopeType;

    /** 适用范围值(JSON 字符串,分类/商品 ID 列表) */
    private String scopeValue;

    /** 状态:0-禁用,1-启用 */
    private Integer status;
}
