package com.lightmall.inventory.service.impl;

import com.lightmall.common.exception.BizException;
import com.lightmall.common.redis.RedisConstants;
import com.lightmall.common.redis.RedisService;
import com.lightmall.inventory.mapper.SkuMapper;
import com.lightmall.inventory.model.entity.Sku;
import com.lightmall.inventory.model.vo.StockVO;
import com.lightmall.inventory.service.StockQueryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 库存查询服务实现
 *
 * <p>查询策略:优先读 Redis {@code lm:product:stock:{skuId}}(实时可用库存,已扣除预扣占用量),
 * 未命中则回源 DB 并预热缓存。上下架状态以 DB 为准。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StockQueryServiceImpl implements StockQueryService {

    private final SkuMapper skuMapper;
    private final RedisService redisService;

    @Override
    public StockVO query(Long skuId) {
        // 1. 回源 DB 获取 SKU(状态以 DB 为准)
        Sku sku = skuMapper.selectById(skuId);
        if (sku == null) {
            throw new BizException(1001, "SKU 不存在: " + skuId);
        }

        StockVO vo = new StockVO();
        vo.setSkuId(skuId);
        vo.setStatus(sku.getStatus());

        // 2. 优先读 Redis 实时库存
        String stockKey = RedisConstants.PRODUCT_STOCK + skuId;
        String stockStr = redisService.get(stockKey);
        if (stockStr != null) {
            vo.setStock(Integer.parseInt(stockStr));
            log.debug("[STOCK-QUERY] 命中缓存 skuId={} stock={}", skuId, vo.getStock());
        } else {
            // 3. 未命中回源 DB 并预热
            vo.setStock(sku.getStock());
            redisService.set(stockKey, String.valueOf(sku.getStock()));
            log.debug("[STOCK-QUERY] 缓存未命中,回源 DB skuId={} stock={}", skuId, vo.getStock());
        }
        return vo;
    }
}
