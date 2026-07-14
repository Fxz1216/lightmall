package com.lightmall.product.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lightmall.common.exception.BizException;
import com.lightmall.common.redis.RedisConstants;
import com.lightmall.common.redis.RedisService;
import com.lightmall.common.result.ResultCode;
import com.lightmall.common.util.JsonUtils;
import com.lightmall.product.mapper.BrandMapper;
import com.lightmall.product.mapper.CategoryMapper;
import com.lightmall.product.mapper.ProductImageMapper;
import com.lightmall.product.mapper.SkuMapper;
import com.lightmall.product.mapper.SpecAttributeMapper;
import com.lightmall.product.mapper.SpuMapper;
import com.lightmall.product.model.entity.Brand;
import com.lightmall.product.model.entity.Category;
import com.lightmall.product.model.entity.ProductImage;
import com.lightmall.product.model.entity.Sku;
import com.lightmall.product.model.entity.SpecAttribute;
import com.lightmall.product.model.entity.Spu;
import com.lightmall.product.model.vo.SkuVO;
import com.lightmall.product.model.vo.SpecVO;
import com.lightmall.product.model.vo.SpuDetailVO;
import com.lightmall.product.service.ProductDetailService;
import com.fasterxml.jackson.core.type.TypeReference;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 商品详情服务实现
 *
 * <p>三级缓存:Caffeine(1min) → Redis(10min) → DB。
 * Caffeine 通过 @Cacheable 声明式缓存,Redis 通过 RedisService 编程式缓存。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProductDetailServiceImpl implements ProductDetailService {

    private final SpuMapper spuMapper;
    private final BrandMapper brandMapper;
    private final CategoryMapper categoryMapper;
    private final ProductImageMapper productImageMapper;
    private final SpecAttributeMapper specAttributeMapper;
    private final SkuMapper skuMapper;
    private final RedisService redisService;

    @Override
    @Cacheable(cacheNames = "product-detail", key = "#spuId", unless = "#result == null")
    public SpuDetailVO getDetail(Long spuId) {
        // 1. Redis 缓存(第二级)
        String redisKey = RedisConstants.PRODUCT_INFO + spuId;
        String json = redisService.get(redisKey);
        if (json != null) {
            log.debug("[商品详情] Redis 缓存命中, spuId={}", spuId);
            return JsonUtils.fromJson(json, SpuDetailVO.class);
        }

        // 2. 回源 DB(第三级)
        log.debug("[商品详情] 缓存未命中,回源 DB, spuId={}", spuId);
        Spu spu = spuMapper.selectById(spuId);
        if (spu == null) {
            throw new BizException(ResultCode.NOT_FOUND, "商品不存在");
        }

        SpuDetailVO vo = new SpuDetailVO();
        vo.setSpuId(spu.getId());
        vo.setName(spu.getName());
        vo.setSubtitle(spu.getSubtitle());
        vo.setCategoryId(spu.getCategoryId());
        vo.setMainImage(spu.getMainImage());
        vo.setDescription(spu.getDescription());
        vo.setUnit(spu.getUnit());
        vo.setMinPrice(spu.getMinPrice());
        vo.setMaxPrice(spu.getMaxPrice());
        vo.setTotalSales(spu.getTotalSales());
        vo.setTotalComment(spu.getTotalComment());
        vo.setAvgRating(spu.getAvgRating());
        vo.setTags(parseTags(spu.getTags()));

        // 品牌
        if (spu.getBrandId() != null) {
            vo.setBrandId(spu.getBrandId());
            Brand brand = brandMapper.selectById(spu.getBrandId());
            if (brand != null) {
                vo.setBrandName(brand.getName());
            }
        }

        // 分类
        if (spu.getCategoryId() != null) {
            Category category = categoryMapper.selectById(spu.getCategoryId());
            if (category != null) {
                vo.setCategoryName(category.getName());
            }
        }

        // 商品图片列表
        List<ProductImage> images = productImageMapper.selectList(
                new LambdaQueryWrapper<ProductImage>()
                        .eq(ProductImage::getSpuId, spuId)
                        .orderByAsc(ProductImage::getSortOrder));
        List<String> imageList = images.stream()
                .map(ProductImage::getImageUrl)
                .collect(Collectors.toList());
        // 若图片表无数据,回退到 SPU 的 image_list JSON 字段
        if (imageList.isEmpty()) {
            imageList = parseImageList(spu.getImageList());
        }
        vo.setImageList(imageList);

        // 规格属性
        List<SpecAttribute> specAttrs = specAttributeMapper.selectList(
                new LambdaQueryWrapper<SpecAttribute>()
                        .eq(SpecAttribute::getSpuId, spuId));
        List<SpecVO> specs = specAttrs.stream().map(a -> {
            SpecVO s = new SpecVO();
            s.setName(a.getName());
            s.setValues(parseSpecValuesJson(a.getValuesJson()));
            return s;
        }).collect(Collectors.toList());
        vo.setSpecs(specs);

        // SKU 列表(仅启用)
        List<Sku> skus = skuMapper.selectList(
                new LambdaQueryWrapper<Sku>()
                        .eq(Sku::getSpuId, spuId)
                        .eq(Sku::getStatus, 1)
                        .orderByAsc(Sku::getPrice));
        List<SkuVO> skuVos = skus.stream().map(this::toSkuVO).collect(Collectors.toList());
        vo.setSkus(skuVos);

        // 3. 写入 Redis 缓存(10min)
        redisService.set(redisKey, JsonUtils.toJson(vo),
                RedisConstants.TTL_PRODUCT_INFO, TimeUnit.SECONDS);
        return vo;
    }

    /**
     * SKU 实体转 VO
     */
    private SkuVO toSkuVO(Sku sku) {
        SkuVO vo = new SkuVO();
        vo.setId(sku.getId());
        vo.setSkuCode(sku.getSkuCode());
        vo.setSpecValues(parseSpecValues(sku.getSpecValues()));
        vo.setPrice(sku.getPrice());
        vo.setMarketPrice(sku.getMarketPrice());
        vo.setStock(sku.getStock());
        vo.setImage(sku.getImage());
        vo.setStatus(sku.getStatus());
        return vo;
    }

    /**
     * tags:逗号分隔字符串 → List
     */
    private List<String> parseTags(String tags) {
        if (tags == null || tags.isBlank()) {
            return Collections.emptyList();
        }
        return Arrays.stream(tags.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toList());
    }

    /**
     * image_list:JSON 字符串 → List
     */
    private List<String> parseImageList(String json) {
        if (json == null || json.isBlank()) {
            return Collections.emptyList();
        }
        try {
            return JsonUtils.fromJson(json, new TypeReference<List<String>>() {});
        } catch (Exception e) {
            log.warn("[商品详情] image_list 解析失败:{}", e.getMessage());
            return Collections.emptyList();
        }
    }

    /**
     * spec_attribute.values_json:JSON 字符串 → List
     */
    private List<String> parseSpecValuesJson(String json) {
        if (json == null || json.isBlank()) {
            return Collections.emptyList();
        }
        try {
            return JsonUtils.fromJson(json, new TypeReference<List<String>>() {});
        } catch (Exception e) {
            log.warn("[商品详情] spec values_json 解析失败:{}", e.getMessage());
            return Collections.emptyList();
        }
    }

    /**
     * sku.spec_values:JSON 字符串 → Map
     */
    private Map<String, String> parseSpecValues(String json) {
        if (json == null || json.isBlank()) {
            return Collections.emptyMap();
        }
        try {
            return JsonUtils.fromJson(json, new TypeReference<Map<String, String>>() {});
        } catch (Exception e) {
            log.warn("[商品详情] sku spec_values 解析失败:{}", e.getMessage());
            return Collections.emptyMap();
        }
    }
}
