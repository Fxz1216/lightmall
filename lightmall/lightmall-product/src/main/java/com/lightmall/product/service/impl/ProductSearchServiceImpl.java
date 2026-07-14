package com.lightmall.product.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lightmall.common.redis.RedisConstants;
import com.lightmall.common.redis.RedisService;
import com.lightmall.common.result.PageResult;
import com.lightmall.common.util.JsonUtils;
import com.lightmall.common.util.Md5Utils;
import com.lightmall.product.mapper.CategoryMapper;
import com.lightmall.product.mapper.SpuMapper;
import com.lightmall.product.model.entity.Category;
import com.lightmall.product.model.dto.ProductSearchDTO;
import com.lightmall.product.model.entity.Spu;
import com.lightmall.product.model.vo.SpuSearchVO;
import com.lightmall.product.service.ProductSearchService;
import com.fasterxml.jackson.core.type.TypeReference;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 商品搜索服务实现
 *
 * <p>多条件搜索 + Redis 缓存(5min TTL,key 由查询参数 MD5 生成)。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProductSearchServiceImpl implements ProductSearchService {

    private final SpuMapper spuMapper;
    private final CategoryMapper categoryMapper;
    private final RedisService redisService;

    @Override
    public PageResult<SpuSearchVO> search(ProductSearchDTO dto) {
        // 1. 构造缓存 key:参数 MD5
        String cacheKey = RedisConstants.PRODUCT_SEARCH + Md5Utils.md5Hex(buildCacheKey(dto));

        // 2. 查询 Redis
        String json = redisService.get(cacheKey);
        if (json != null) {
            log.debug("[商品搜索] Redis 缓存命中, key={}", cacheKey);
            return JsonUtils.fromJson(json, new TypeReference<PageResult<SpuSearchVO>>() {});
        }

        // 3. 构造查询条件
        LambdaQueryWrapper<Spu> wrapper = new LambdaQueryWrapper<>();
        // 仅上架商品
        wrapper.eq(Spu::getStatus, 1);

        // 关键词:匹配名称或副标题
        if (StringUtils.hasText(dto.getKeyword())) {
            String kw = dto.getKeyword();
            wrapper.and(w -> w.like(Spu::getName, kw).or().like(Spu::getSubtitle, kw));
        }
        // 分类:递归查出该分类及所有子分类 ID,用 IN 查询
        //(前端导航传的是一级分类,但商品挂在三级分类下)
        if (dto.getCategoryId() != null) {
            List<Long> categoryIds = collectCategoryIds(dto.getCategoryId());
            wrapper.in(Spu::getCategoryId, categoryIds);
        }
        // 品牌
        if (dto.getBrandId() != null) {
            wrapper.eq(Spu::getBrandId, dto.getBrandId());
        }
        // 价格区间(取交集:spu.maxPrice >= minPrice 且 spu.minPrice <= maxPrice)
        if (dto.getMinPrice() != null) {
            wrapper.ge(Spu::getMaxPrice, dto.getMinPrice());
        }
        if (dto.getMaxPrice() != null) {
            wrapper.le(Spu::getMinPrice, dto.getMaxPrice());
        }

        // 排序
        String sortBy = dto.getSortBy();
        if ("sales".equals(sortBy)) {
            wrapper.orderByDesc(Spu::getTotalSales);
        } else if ("price_asc".equals(sortBy)) {
            wrapper.orderByAsc(Spu::getMinPrice);
        } else if ("price_desc".equals(sortBy)) {
            wrapper.orderByDesc(Spu::getMinPrice);
        } else {
            // newest 或默认:按创建时间倒序
            wrapper.orderByDesc(Spu::getCreateTime);
        }

        // 4. 分页查询
        IPage<Spu> page = new Page<>(dto.getPage(), dto.getSize());
        IPage<Spu> result = spuMapper.selectPage(page, wrapper);

        // 5. 实体转 VO
        List<SpuSearchVO> records = result.getRecords().stream()
                .map(this::toSearchVO)
                .collect(Collectors.toList());
        PageResult<SpuSearchVO> pageResult = PageResult.of(result, records);

        // 6. 写入 Redis(5min)
        redisService.set(cacheKey, JsonUtils.toJson(pageResult),
                RedisConstants.TTL_PRODUCT_SEARCH, TimeUnit.SECONDS);
        log.debug("[商品搜索] 回源 DB 并写入缓存, key={}, total={}", cacheKey, result.getTotal());
        return pageResult;
    }

    /**
     * 递归收集指定分类及其所有子分类 ID
     * <p>用于按一级/二级分类搜索时,包含其下所有三级分类的商品。</p>
     */
    private List<Long> collectCategoryIds(Long rootId) {
        List<Long> result = new java.util.ArrayList<>();
        result.add(rootId);
        // 查直接子分类
        List<Category> children = categoryMapper.selectList(
                new LambdaQueryWrapper<Category>().eq(Category::getParentId, rootId));
        for (Category child : children) {
            result.addAll(collectCategoryIds(child.getId()));
        }
        return result;
    }

    private String buildCacheKey(ProductSearchDTO dto) {
        return String.join("|",
                nullToEmpty(dto.getKeyword()),
                nullToEmpty(dto.getCategoryId()),
                nullToEmpty(dto.getBrandId()),
                nullToEmpty(dto.getMinPrice()),
                nullToEmpty(dto.getMaxPrice()),
                nullToEmpty(dto.getSortBy()),
                nullToEmpty(dto.getPage()),
                nullToEmpty(dto.getSize()));
    }

    private String nullToEmpty(Object o) {
        return o == null ? "" : o.toString();
    }

    /**
     * SPU 转 搜索 VO
     */
    private SpuSearchVO toSearchVO(Spu spu) {
        SpuSearchVO vo = new SpuSearchVO();
        vo.setSpuId(spu.getId());
        vo.setName(spu.getName());
        vo.setSubtitle(spu.getSubtitle());
        vo.setMainImage(spu.getMainImage());
        vo.setMinPrice(spu.getMinPrice());
        vo.setMaxPrice(spu.getMaxPrice());
        vo.setTotalSales(spu.getTotalSales());
        vo.setAvgRating(spu.getAvgRating());
        vo.setTags(parseTags(spu.getTags()));
        return vo;
    }

    /**
     * tags 字段:逗号分隔字符串 → List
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
}
