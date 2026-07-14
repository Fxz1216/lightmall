package com.lightmall.order.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.lightmall.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.time.LocalDateTime;

/**
 * 订单主表实体
 *
 * <p>对应表 t_order。订单 ID 使用雪花算法(由 Service 显式注入),
 * 含逻辑删除字段,故继承 {@link BaseEntity}。</p>
 *
 * <p>address_snapshot 为 JSON 列,这里用 String 承载 JSON 文本,
 * 由业务层负责序列化/反序列化,保证与 MySQL JSON 类型兼容。</p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_order")
public class TOrder extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 订单号(展示用,唯一) */
    private String orderNo;

    /** 用户 ID */
    private Long userId;

    /** 订单状态:0-待支付,1-待发货,2-待收货,3-已完成,4-已关闭,5-售后中 */
    private Integer status;

    /** 商品总金额(分) */
    private Integer totalAmount;

    /** 优惠金额(分) */
    private Integer discountAmount;

    /** 运费(分) */
    private Integer freightAmount;

    /** 实付金额(分) */
    private Integer payAmount;

    /** 支付方式:1-微信,2-支付宝 */
    private Integer payType;

    /** 支付时间 */
    private LocalDateTime payTime;

    /** 第三方支付流水号 */
    private String payTradeNo;

    /** 配送方式:1-快递 */
    private Integer deliveryType;

    /** 配送费(分) */
    private Integer deliveryFee;

    /** 物流单号 */
    private String deliveryNo;

    /** 物流公司 */
    private String deliveryCompany;

    /** 发货时间 */
    private LocalDateTime deliveryTime;

    /** 收货时间 */
    private LocalDateTime receiveTime;

    /** 关闭时间 */
    private LocalDateTime closeTime;

    /** 关闭原因 */
    private String closeReason;

    /** 买家备注 */
    private String buyerRemark;

    /** 收货地址快照(JSON 文本) */
    private String addressSnapshot;

    // createTime / updateTime / isDeleted 继承自 BaseEntity
}
