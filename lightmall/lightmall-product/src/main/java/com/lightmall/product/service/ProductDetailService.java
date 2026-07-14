package com.lightmall.product.service;

import com.lightmall.product.model.vo.SpuDetailVO;

/**
 * 商品详情服务
 */
public interface ProductDetailService {

    /**
     * 获取商品详情
     *
     * <p>采用三级缓存:Caffeine(1min) → Redis(10min) → DB,聚合 SPU+品牌+分类+图片+规格+SKU。</p>
     *
     * @param spuId SPU ID
     * @return 商品详情
     */
    SpuDetailVO getDetail(Long spuId);
}
