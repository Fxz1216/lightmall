package com.lightmall.product.service;

import com.lightmall.product.model.vo.CategoryTreeVO;

import java.util.List;

/**
 * 分类服务
 */
public interface CategoryService {

    /**
     * 获取三级分类树
     *
     * <p>使用 Redis 缓存(CATEGORY_TREE,30min TTL),未命中时查询 DB 并在内存中构建树。</p>
     *
     * @return 三级分类树列表
     */
    List<CategoryTreeVO> getCategoryTree();
}
