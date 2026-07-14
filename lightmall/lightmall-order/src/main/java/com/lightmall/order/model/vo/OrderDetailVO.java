package com.lightmall.order.model.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 订单详情 VO
 *
 * <p>对应接口:GET /order/{orderNo}。包含完整订单信息、商品明细、操作日志,
 * 并将 address_snapshot(JSON 文本)解析为结构化对象返回前端。</p>
 */
@Data
public class OrderDetailVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 订单号 */
    private String orderNo;

    /** 用户 ID */
    private Long userId;

    /** 订单状态 */
    private Integer status;

    /** 状态文案 */
    private String statusText;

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

    /** 收货地址快照(解析后) */
    private AddressSnapshotVO addressSnapshot;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 订单商品明细列表 */
    private List<OrderItemVO> items;

    /** 订单操作日志列表(按时间正序) */
    private List<OrderLogVO> logs;
}
