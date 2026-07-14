package com.lightmall.order.feign.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * SKU 实时信息 VO(Feign 契约)
 *
 * <p>对齐 product-service 的 SkuRealtimeVO,用于 Feign 反序列化。
 * 接口:GET /product/sku/{skuId}/realtime</p>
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
