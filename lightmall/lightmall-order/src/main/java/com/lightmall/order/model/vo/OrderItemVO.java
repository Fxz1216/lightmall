package com.lightmall.order.model.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 订单明细 VO(详情页完整信息)
 */
@Data
public class OrderItemVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 明细 ID */
    private Long id;

    /** SKU ID */
    private Long skuId;

    /** SPU ID */
    private Long spuId;

    /** SPU 名称 */
    private String spuName;

    /** SKU 规格描述 */
    private String skuSpec;

    /** SKU 图片 */
    private String skuImage;

    /** 单价(分) */
    private Integer unitPrice;

    /** 购买数量 */
    private Integer quantity;

    /** 小计金额(分) */
    private Integer totalPrice;
}
