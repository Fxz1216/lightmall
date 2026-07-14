package com.lightmall.product.service;

import com.lightmall.common.result.PageResult;
import com.lightmall.product.model.dto.ProductSearchDTO;
import com.lightmall.product.model.vo.SpuSearchVO;

/**
 * 商品搜索服务
 */
public interface ProductSearchService {

    /**
     * 商品搜索
     *
     * <p>支持关键词、分类、品牌、价格区间、排序等多条件搜索,
     * 搜索结果使用 Redis 缓存(5min TTL,key 由参数 MD5 生成)。</p>
     *
     * @param dto 搜索参数
     * @return 分页搜索结果
     */
    PageResult<SpuSearchVO> search(ProductSearchDTO dto);
}
