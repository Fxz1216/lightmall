package com.lightmall.inventory.service;

import com.lightmall.inventory.model.vo.StockVO;

/**
 * 库存查询服务
 *
 * <p>优先读 Redis 缓存,未命中回源 DB 并预热。</p>
 */
public interface StockQueryService {

    /**
     * 查询 SKU 库存
     *
     * @param skuId SKU ID
     * @return 库存视图(skuId / stock / status / reservedStock)
     */
    StockVO query(Long skuId);
}
