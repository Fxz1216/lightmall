package com.lightmall.coupon.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.lightmall.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 用户优惠券实体 - 对应表结构设计文档 5.2 user_coupon 表
 *
 * <p>status 取值:0-未使用,1-已使用,2-已过期,3-已锁定(下单占位)。</p>
 *
 * <p>注意:user_coupon 表无 update_time/is_deleted 字段,这里用 @TableField(exist=false)
 * 屏蔽父类字段,仅保留 create_time 自动填充。</p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("user_coupon")
public class UserCoupon extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 用户 ID */
    private Long userId;

    /** 优惠券模板 ID */
    private Long templateId;

    /** 优惠券码(雪花算法生成,唯一) */
    private String couponCode;

    /** 状态:0-未使用,1-已使用,2-已过期,3-已锁定 */
    private Integer status;

    /** 关联订单 ID(锁定/核销时回填) */
    private Long orderId;

    /** 锁定时间(下单占位时回填) */
    private LocalDateTime lockTime;

    /** 核销时间(支付成功时回填) */
    private LocalDateTime useTime;

    /** 过期时间(领取时 = now + valid_days) */
    private LocalDateTime expireTime;

    /** 父类 update_time 在本表不存在,屏蔽自动填充 */
    @TableField(exist = false)
    private LocalDateTime updateTime;

    /** 父类 is_deleted 在本表不存在,屏蔽逻辑删除 */
    @TableField(exist = false)
    private Integer isDeleted;
}
