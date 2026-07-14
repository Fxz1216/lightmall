package com.lightmall.product.controller;

import com.lightmall.common.result.PageResult;
import com.lightmall.common.result.Result;
import com.lightmall.product.model.dto.ProductSearchDTO;
import com.lightmall.product.model.vo.SkuRealtimeVO;
import com.lightmall.product.model.vo.SpuDetailVO;
import com.lightmall.product.model.vo.SpuSearchVO;
import com.lightmall.product.service.ProductDetailService;
import com.lightmall.product.service.ProductSearchService;
import com.lightmall.product.service.SkuRealtimeService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 商品 Controller(C 端)
 *
 * <p>对应接口文档:
 * <ul>
 *   <li>3.2 GET /product/search → 商品搜索</li>
 *   <li>3.3 GET /product/detail/{spuId} → 商品详情</li>
 *   <li>3.4 GET /product/sku/{skuId}/realtime → SKU 实时信息</li>
 * </ul>
 * </p>
 */
@RestController
@RequestMapping("/product")
@RequiredArgsConstructor
public class ProductController {

    private final ProductSearchService productSearchService;
    private final ProductDetailService productDetailService;
    private final SkuRealtimeService skuRealtimeService;

    /**
     * 商品搜索
     */
    @GetMapping("/search")
    public Result<PageResult<SpuSearchVO>> search(@ModelAttribute ProductSearchDTO dto) {
        return Result.success(productSearchService.search(dto));
    }

    /**
     * 商品详情
     */
    @GetMapping("/detail/{spuId}")
    public Result<SpuDetailVO> detail(@PathVariable Long spuId) {
        return Result.success(productDetailService.getDetail(spuId));
    }

    /**
     * SKU 实时信息(价格/库存/状态)
     */
    @GetMapping("/sku/{skuId}/realtime")
    public Result<SkuRealtimeVO> skuRealtime(@PathVariable Long skuId) {
        return Result.success(skuRealtimeService.getRealtime(skuId));
    }
}
