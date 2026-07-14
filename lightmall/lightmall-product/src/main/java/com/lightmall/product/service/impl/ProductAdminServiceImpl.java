package com.lightmall.product.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lightmall.common.exception.BizException;
import com.lightmall.common.redis.RedisConstants;
import com.lightmall.common.redis.RedisService;
import com.lightmall.common.result.PageResult;
import com.lightmall.common.result.ResultCode;
import com.lightmall.product.mapper.SkuMapper;
import com.lightmall.product.mapper.SpuMapper;
import com.lightmall.product.model.entity.Sku;
import com.lightmall.product.model.entity.Spu;
import com.lightmall.product.model.vo.SpuAdminVO;
import com.lightmall.product.service.ProductAdminService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 商品管理服务实现(B 端)
 *
 * <p>上下架 / 改库存时同步清除 Caffeine 与 Redis 缓存,保证数据一致性。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProductAdminServiceImpl implements ProductAdminService {

    private final SpuMapper spuMapper;
    private final SkuMapper skuMapper;
    private final RedisService redisService;
    private final CacheManager cacheManager;

    /** Caffeine 商品详情缓存名 */
    private static final String DETAIL_CACHE = "product-detail";

    @Override
    public Long addSpu(Spu spu) {
        if (spu.getStatus() == null) {
            spu.setStatus(0); // 默认草稿
        }
        spuMapper.insert(spu);
        log.info("[商品管理] 新增商品, spuId={}, name={}", spu.getId(), spu.getName());
        return spu.getId();
    }

    @Override
    public Long addSku(Sku sku) {
        if (sku.getStatus() == null) {
            sku.setStatus(1); // 默认启用
        }
        if (sku.getStock() == null) {
            sku.setStock(0);
        }
        // skuCode 未传则自动生成(保证唯一)
        if (sku.getSkuCode() == null || sku.getSkuCode().isBlank()) {
            sku.setSkuCode("SKU" + System.currentTimeMillis() + (int)(Math.random() * 1000));
        }
        skuMapper.insert(sku);

        // 更新所属 SPU 的 minPrice/maxPrice
        Long spuId = sku.getSpuId();
        if (spuId != null) {
            refreshSpuPriceRange(spuId);
        }

        log.info("[商品管理] 新增 SKU, skuId={}, spuId={}, price={}",
                sku.getId(), sku.getSpuId(), sku.getPrice());
        return sku.getId();
    }

    /**
     * 重新计算并更新 SPU 的 minPrice/maxPrice(基于其所有启用的 SKU)
     */
    private void refreshSpuPriceRange(Long spuId) {
        List<Sku> skus = skuMapper.selectList(
                new LambdaQueryWrapper<Sku>()
                        .eq(Sku::getSpuId, spuId)
                        .eq(Sku::getStatus, 1));
        if (skus.isEmpty()) {
            return;
        }
        Integer min = skus.stream()
                .map(Sku::getPrice)
                .filter(p -> p != null)
                .min(Integer::compareTo)
                .orElse(null);
        Integer max = skus.stream()
                .map(Sku::getPrice)
                .filter(p -> p != null)
                .max(Integer::compareTo)
                .orElse(null);
        spuMapper.update(null,
                new LambdaUpdateWrapper<Spu>()
                        .eq(Spu::getId, spuId)
                        .set(Spu::getMinPrice, min)
                        .set(Spu::getMaxPrice, max));
    }

    /**
     * 修改商品状态(含审核流程校验)
     *
     * <p>状态定义:0-草稿,1-上架,2-下架,3-待审核,4-审核驳回</p>
     * <p>合法转换:</p>
     * <ul>
     *   <li>0 → 3 (商家提交审核)</li>
     *   <li>3 → 1 (后台审核通过)</li>
     *   <li>3 → 4 (后台审核驳回)</li>
     *   <li>4 → 3 (商家重新提交审核)</li>
     *   <li>1 → 2 (商家下架)</li>
     *   <li>2 → 1 (商家上架,已审核过)</li>
     * </ul>
     */
    @Override
    @CacheEvict(cacheNames = DETAIL_CACHE, key = "#spuId")
    public void updateSpuStatus(Long spuId, Integer status) {
        Spu spu = spuMapper.selectById(spuId);
        if (spu == null) {
            throw new BizException(ResultCode.NOT_FOUND, "商品不存在");
        }
        Integer current = spu.getStatus();
        if (!isValidTransition(current, status)) {
            throw new BizException(ResultCode.BAD_REQUEST, "非法状态变更: " + current + " → " + status);
        }
        spuMapper.update(null,
                new LambdaUpdateWrapper<Spu>()
                        .eq(Spu::getId, spuId)
                        .set(Spu::getStatus, status));
        // 清除 Redis 商品详情缓存
        redisService.delete(RedisConstants.PRODUCT_INFO + spuId);
        log.info("[商品管理] 修改商品状态, spuId={}, {} → {}", spuId, current, status);
    }

    /** 校验状态转换是否合法 */
    private boolean isValidTransition(Integer from, Integer to) {
        if (from == null || to == null) return false;
        // 合法转换映射
        return (from == 0 && to == 3)   // 草稿 → 待审核
                || (from == 3 && to == 1) // 待审核 → 上架(通过)
                || (from == 3 && to == 4) // 待审核 → 驳回
                || (from == 4 && to == 3) // 驳回 → 待审核(重新提交)
                || (from == 1 && to == 2) // 上架 → 下架
                || (from == 2 && to == 1) // 下架 → 上架(已审核过)
                || (from == 2 && to == 3); // 下架 → 待审核(可选,重新审核)
    }

    /**
     * 修改 SKU 库存
     *
     * <p>同步清除 SKU 实时缓存与所属 SPU 的详情缓存(Caffeine + Redis)。</p>
     */
    @Override
    public void updateStock(Long skuId, Integer stock) {
        Sku sku = skuMapper.selectById(skuId);
        if (sku == null) {
            throw new BizException(ResultCode.NOT_FOUND, "SKU 不存在");
        }
        Long spuId = sku.getSpuId();

        skuMapper.update(null,
                new LambdaUpdateWrapper<Sku>()
                        .eq(Sku::getId, skuId)
                        .set(Sku::getStock, stock));

        // 清除 Redis:SKU 实时信息 + 库存
        redisService.delete(RedisConstants.PRODUCT_SKU + skuId);
        redisService.delete(RedisConstants.PRODUCT_STOCK + skuId);

        // 清除所属 SPU 的详情缓存(Caffeine + Redis)
        if (spuId != null) {
            redisService.delete(RedisConstants.PRODUCT_INFO + spuId);
            Cache cache = cacheManager.getCache(DETAIL_CACHE);
            if (cache != null) {
                cache.evict(spuId);
            }
        }
        log.info("[商品管理] 修改库存, skuId={}, stock={}", skuId, stock);
    }

    @Override
    public PageResult<SpuAdminVO> listAdmin(Integer page, Integer size, Integer status, Long shopId) {
        LambdaQueryWrapper<Spu> wrapper = new LambdaQueryWrapper<Spu>()
                .orderByDesc(Spu::getCreateTime);
        if (status != null) {
            wrapper.eq(Spu::getStatus, status);
        }
        if (shopId != null) {
            wrapper.eq(Spu::getShopId, shopId);
        }

        IPage<Spu> p = new Page<>(page == null ? 1 : page, size == null ? 20 : size);
        IPage<Spu> result = spuMapper.selectPage(p, wrapper);

        List<SpuAdminVO> records = new ArrayList<>(result.getRecords().size());
        for (Spu spu : result.getRecords()) {
            SpuAdminVO vo = new SpuAdminVO();
            vo.setSpuId(spu.getId());
            vo.setName(spu.getName());
            vo.setSubtitle(spu.getSubtitle());
            vo.setMainImage(spu.getMainImage());
            vo.setMinPrice(spu.getMinPrice());
            vo.setMaxPrice(spu.getMaxPrice());
            vo.setTotalSales(spu.getTotalSales());
            vo.setAvgRating(spu.getAvgRating());
            vo.setStatus(spu.getStatus());
            vo.setShopId(spu.getShopId());
            records.add(vo);
        }

        return PageResult.of(result, records);
    }
}
