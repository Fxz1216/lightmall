package com.lightmall.product.service;

import com.lightmall.common.result.PageResult;
import com.lightmall.product.model.entity.Sku;
import com.lightmall.product.model.entity.Spu;
import com.lightmall.product.model.vo.SpuAdminVO;

/**
 * 商品管理服务(B 端)
 */
public interface ProductAdminService {

    /**
     * 新增商品(SPU)
     *
     * @param spu 商品信息
     * @return 新生成的 SPU ID
     */
    Long addSpu(Spu spu);

    /**
     * 新增 SKU
     *
     * <p>同时更新所属 SPU 的 minPrice/maxPrice。</p>
     *
     * @param sku SKU 信息
     * @return 新生成的 SKU ID
     */
    Long addSku(Sku sku);

    /**
     * 修改商品上下架状态
     *
     * <p>同时清除该商品的 Caffeine 与 Redis 缓存。</p>
     *
     * @param spuId  SPU ID
     * @param status 状态:0-草稿,1-上架,2-下架
     */
    void updateSpuStatus(Long spuId, Integer status);

    /**
     * 修改 SKU 库存
     *
     * @param skuId SKU ID
     * @param stock 新库存数量
     */
    void updateStock(Long skuId, Integer stock);

    /**
     * B 端商品分页列表(含全部状态)
     *
     * @param page   页码
     * @param size   每页条数
     * @param status 商品状态筛选(null 查全部):0-草稿,1-上架,2-下架
     * @param shopId 店铺 ID 筛选(null 查全部)
     * @return 分页结果
     */
    PageResult<SpuAdminVO> listAdmin(Integer page, Integer size, Integer status, Long shopId);
}
