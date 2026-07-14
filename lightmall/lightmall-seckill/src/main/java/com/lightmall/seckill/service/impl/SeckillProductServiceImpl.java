package com.lightmall.seckill.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lightmall.common.redis.RedisConstants;
import com.lightmall.common.redis.RedisService;
import com.lightmall.common.result.Result;
import com.lightmall.seckill.feign.ProductFeignClient;
import com.lightmall.seckill.mapper.SeckillProductMapper;
import com.lightmall.seckill.model.entity.SeckillProduct;
import com.lightmall.seckill.model.vo.SeckillProductVO;
import com.lightmall.seckill.service.SeckillProductService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class SeckillProductServiceImpl implements SeckillProductService {

    private final SeckillProductMapper productMapper;
    private final RedisService redisService;
    private final ProductFeignClient productFeignClient;

    @Override
    public List<SeckillProductVO> listBySession(Long sessionId) {
        List<SeckillProduct> list = productMapper.selectList(
                new LambdaQueryWrapper<SeckillProduct>()
                        .eq(SeckillProduct::getSessionId, sessionId)
                        .eq(SeckillProduct::getStatus, 1)
                        .orderByAsc(SeckillProduct::getSortOrder));
        return list.stream().map(this::toVO).collect(Collectors.toList());
    }

    @Override
    public SeckillProduct getById(Long seckillId) {
        return productMapper.selectById(seckillId);
    }

    @Override
    public SeckillProductVO getVO(Long seckillId) {
        return toVO(getById(seckillId));
    }

    private SeckillProductVO toVO(SeckillProduct p) {
        if (p == null) return null;
        // 从 Redis 读实时剩余库存
        String stockKey = RedisConstants.SECKILL_STOCK + p.getId() + ":" + p.getSkuId();
        String remaining = redisService.get(stockKey);
        Integer remainingStock = remaining != null ? Integer.valueOf(remaining) : p.getSeckillStock();

        SeckillProductVO vo = SeckillProductVO.builder()
                .id(p.getId())
                .sessionId(p.getSessionId())
                .skuId(p.getSkuId())
                .spuId(p.getSpuId())
                .seckillPrice(p.getSeckillPrice())
                .seckillStock(p.getSeckillStock())
                .limitPerUser(p.getLimitPerUser())
                .sortOrder(p.getSortOrder())
                .status(p.getStatus())
                .remainingStock(remainingStock)
                .build();

        // Feign 查 SKU 信息,填充商品名/图片/原价
        try {
            Result<Map<String, Object>> resp = productFeignClient.getSkuRealtime(p.getSkuId());
            if (resp != null && resp.isSuccess() && resp.getData() != null) {
                Map<String, Object> sku = resp.getData();
                vo.setSpuName(sku.get("spuName") == null ? null : sku.get("spuName").toString());
                vo.setSkuImage(sku.get("skuImage") == null ? null : sku.get("skuImage").toString());
                Object price = sku.get("price");
                if (price instanceof Number) {
                    vo.setOriginalPrice(((Number) price).intValue());
                } else if (price != null) {
                    vo.setOriginalPrice(Integer.valueOf(price.toString()));
                }
            }
        } catch (Exception e) {
            log.warn("[秒杀VO] Feign 查 SKU 失败 skuId={}: {}", p.getSkuId(), e.getMessage());
        }

        return vo;
    }
}
