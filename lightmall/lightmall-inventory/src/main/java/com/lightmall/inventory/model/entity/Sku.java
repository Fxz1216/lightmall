package com.lightmall.inventory.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.lightmall.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * SKU 实体(库存服务视角)
 *
 * <p>复用商品服务的 {@code sku} 表,库存服务仅关注库存与上下架状态,
 * 故只映射库存相关字段(id/spuId/skuCode/price/stock/status)。
 * 其余字段(spec_values/market_price/cost_price/image 等)不在此映射。</p>
 *
 * <p>表结构见 {@code sql/01_lightmall_schema.sql} 2.4 节。</p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sku")
public class Sku extends BaseEntity {

    /** SPU ID */
    private Long spuId;

    /** SKU 编码(业务唯一) */
    private String skuCode;

    /** 售价(分) */
    private Integer price;

    /** 库存数量 */
    private Integer stock;

    /** 状态:0-下架,1-上架 */
    private Integer status;
}
