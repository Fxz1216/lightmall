package com.lightmall.product.service.impl;

import com.lightmall.common.exception.BizException;
import com.lightmall.common.redis.RedisConstants;
import com.lightmall.common.redis.RedisService;
import com.lightmall.common.result.ResultCode;
import com.lightmall.common.util.JsonUtils;
import com.lightmall.product.mapper.SkuMapper;
import com.lightmall.product.mapper.SpuMapper;
import com.lightmall.product.model.entity.Sku;
import com.lightmall.product.model.entity.Spu;
import com.lightmall.product.model.vo.SkuRealtimeVO;
import com.lightmall.product.service.SkuRealtimeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

/**
 * SKU 实时信息服务实现
 *
 * <p>Redis 缓存(10min TTL),未命中回源 DB。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SkuRealtimeServiceImpl implements SkuRealtimeService {

    private final SkuMapper skuMapper;
    private final SpuMapper spuMapper;
    private final RedisService redisService;

    @Override
    public SkuRealtimeVO getRealtime(Long skuId) {
        String redisKey = RedisConstants.PRODUCT_SKU + skuId;

        // 1. 查询 Redis
        String json = redisService.get(redisKey);
        if (json != null) {
            log.debug("[SKU实时] Redis 缓存命中, skuId={}", skuId);
            return JsonUtils.fromJson(json, SkuRealtimeVO.class);
        }

        // 2. 回源 DB
        Sku sku = skuMapper.selectById(skuId);
        if (sku == null) {
            throw new BizException(ResultCode.NOT_FOUND, "SKU 不存在");
        }

        SkuRealtimeVO vo = new SkuRealtimeVO();
        vo.setSkuId(sku.getId());
        vo.setSpuId(sku.getSpuId());
        vo.setPrice(sku.getPrice());
        vo.setStock(sku.getStock());
        vo.setStatus(sku.getStatus());
        vo.setSkuSpec(sku.getSpecValues());
        vo.setSkuImage(sku.getImage());

        // 3. 查 SPU 获取商品名
        Spu spu = spuMapper.selectById(sku.getSpuId());
        if (spu != null) {
            vo.setSpuName(spu.getName());
        }

        // 4. 写入 Redis(10min)
        redisService.set(redisKey, JsonUtils.toJson(vo),
                RedisConstants.TTL_PRODUCT_SKU, TimeUnit.SECONDS);
        log.debug("[SKU实时] 回源 DB 并写入缓存, skuId={}", skuId);
        return vo;
    }
}
