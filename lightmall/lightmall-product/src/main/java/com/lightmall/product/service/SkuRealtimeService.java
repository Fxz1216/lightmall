package com.lightmall.product.service;

import com.lightmall.product.model.vo.SkuRealtimeVO;

/**
 * SKU 实时信息服务
 */
public interface SkuRealtimeService {

    /**
     * 获取 SKU 实时信息(价格/库存/状态)
     *
     * <p>使用 Redis 缓存(10min TTL),未命中回源 DB。</p>
     *
     * @param skuId SKU ID
     * @return SKU 实时信息
     */
    SkuRealtimeVO getRealtime(Long skuId);
}
