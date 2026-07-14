package com.lightmall.product.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lightmall.common.redis.RedisConstants;
import com.lightmall.common.redis.RedisService;
import com.lightmall.common.util.JsonUtils;
import com.lightmall.product.mapper.CategoryMapper;
import com.lightmall.product.model.entity.Category;
import com.lightmall.product.model.vo.CategoryTreeVO;
import com.lightmall.product.service.CategoryService;
import com.fasterxml.jackson.core.type.TypeReference;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 分类服务实现
 *
 * <p>三级分类树构建,Redis 缓存(CATEGORY_TREE,30min TTL)。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CategoryServiceImpl implements CategoryService {

    private final CategoryMapper categoryMapper;
    private final RedisService redisService;

    @Override
    public List<CategoryTreeVO> getCategoryTree() {
        // 1. 查询 Redis 缓存
        String json = redisService.get(RedisConstants.CATEGORY_TREE);
        if (json != null) {
            log.debug("[分类树] Redis 缓存命中");
            return JsonUtils.fromJson(json, new TypeReference<List<CategoryTreeVO>>() {});
        }

        // 2. 查询 DB:仅启用的分类,按 level、sort_order 排序
        List<Category> list = categoryMapper.selectList(
                new LambdaQueryWrapper<Category>()
                        .eq(Category::getStatus, 1)
                        .orderByAsc(Category::getLevel)
                        .orderByAsc(Category::getSortOrder)
        );

        // 3. 内存中构建三级树
        List<CategoryTreeVO> tree = buildTree(list);

        // 4. 写入 Redis 缓存(30min)
        redisService.set(RedisConstants.CATEGORY_TREE, JsonUtils.toJson(tree),
                RedisConstants.TTL_CATEGORY_TREE, TimeUnit.SECONDS);
        log.debug("[分类树] 回源 DB 并写入缓存,节点数={}", list.size());
        return tree;
    }

    /**
     * 构建三级分类树
     */
    private List<CategoryTreeVO> buildTree(List<Category> list) {
        // 一级分类
        List<CategoryTreeVO> roots = list.stream()
                .filter(c -> c.getLevel() != null && c.getLevel() == 1)
                .map(this::toVO)
                .collect(Collectors.toList());

        // 二级、三级填充
        for (CategoryTreeVO root : roots) {
            List<CategoryTreeVO> level2 = list.stream()
                    .filter(c -> c.getLevel() != null && c.getLevel() == 2
                            && root.getId().equals(c.getParentId()))
                    .map(this::toVO)
                    .collect(Collectors.toList());
            for (CategoryTreeVO l2 : level2) {
                List<CategoryTreeVO> level3 = list.stream()
                        .filter(c -> c.getLevel() != null && c.getLevel() == 3
                                && l2.getId().equals(c.getParentId()))
                        .map(this::toVO)
                        .collect(Collectors.toList());
                l2.setChildren(level3);
            }
            root.setChildren(level2);
        }
        return roots;
    }

    /**
     * 实体转 VO
     */
    private CategoryTreeVO toVO(Category c) {
        CategoryTreeVO vo = new CategoryTreeVO();
        vo.setId(c.getId());
        vo.setName(c.getName());
        vo.setIcon(c.getIcon());
        return vo;
    }
}
