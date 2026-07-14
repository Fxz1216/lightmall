package com.lightmall.order.model.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 订单列表项 VO(简略)
 *
 * <p>对应接口:GET /order/list 列表中的每一项,仅展示摘要信息与首图。</p>
 */
@Data
public class OrderListVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 订单号 */
    private String orderNo;

    /** 订单状态:0-待支付,1-待发货,2-待收货,3-已完成,4-已关闭,5-售后中 */
    private Integer status;

    /** 状态文案 */
    private String statusText;

    /** 商品总金额(分) */
    private Integer totalAmount;

    /** 实付金额(分) */
    private Integer payAmount;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 订单商品简略列表(用于列表页缩略展示) */
    private List<SimpleOrderItemVO> items;

    /**
     * 订单商品简略项
     */
    @Data
    public static class SimpleOrderItemVO implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;
        /** SKU 图片 */
        private String skuImage;
        /** SPU 名称 */
        private String spuName;
        /** SKU 规格描述 */
        private String skuSpec;
        /** 单价(分) */
        private Integer unitPrice;
        /** 购买数量 */
        private Integer quantity;
    }
}
