package com.lightmall.product.model.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * SKU 实时信息 VO
 *
 * <p>对应接口:GET /product/sku/{skuId}/realtime,用于展示实时价格/库存/状态。</p>
 */
@Data
public class SkuRealtimeVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** SKU ID */
    private Long skuId;

    /** 所属 SPU ID */
    private Long spuId;

    /** SPU 名称 */
    private String spuName;

    /** SKU 规格描述 */
    private String skuSpec;

    /** SKU 主图 */
    private String skuImage;

    /** 售价(分) */
    private Integer price;

    /** 库存数量 */
    private Integer stock;

    /** 状态:0-禁用,1-启用 */
    private Integer status;
}
