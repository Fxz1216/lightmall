package com.lightmall.order.model.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 购物车项 VO(聚合 SKU 实时信息)
 *
 * <p>对应接口文档 4.2 购物车列表中的每一项,实时价格/库存来自 product-service。</p>
 */
@Data
public class CartItemVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 购物车项 ID */
    private Long id;

    /** SKU ID */
    private Long skuId;

    /** SPU 名称 */
    private String spuName;

    /** SKU 规格描述 */
    private String skuSpec;

    /** SKU 图片 */
    private String skuImage;

    /** 单价(分,实时) */
    private Integer price;

    /** 购买数量 */
    private Integer quantity;

    /** 实时库存 */
    private Integer stock;

    /** 是否选中:0-否,1-是 */
    private Integer selected;

    /** 小计金额(分) = price * quantity */
    private Integer subtotal;
}
