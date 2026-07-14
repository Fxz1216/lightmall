package com.lightmall.inventory.model.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 库存查询 VO
 */
@Data
public class StockVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** SKU ID */
    private Long skuId;

    /** 可用库存(Redis 实时值,已扣除预扣占用量) */
    private Integer stock;

    /** 状态:0-下架,1-上架 */
    private Integer status;

    /** 预扣占用量(该 SKU 已被预扣但未确认的总量,查询接口无 orderNo 上下文时为 0) */
    private Integer reservedStock;

    public StockVO() {
        this.reservedStock = 0;
    }
}
