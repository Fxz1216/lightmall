package com.lightmall.order.feign;

import com.lightmall.common.result.Result;
import com.lightmall.order.feign.vo.SkuRealtimeVO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * 商品服务 Feign 客户端
 *
 * <p>调用 lightmall-product 获取 SKU 实时价格与库存。所有 Feign 接口的
 * context-path 为 /api/v1,故 URL 路径需带 /api/v1 前缀。</p>
 */
@FeignClient(name = "lightmall-product")
public interface ProductFeignClient {

    /**
     * 获取 SKU 实时信息(价格/库存/状态)
     *
     * @param skuId SKU ID
     * @return Result&lt;SkuRealtimeVO&gt;
     */
    @GetMapping("/api/v1/product/sku/{skuId}/realtime")
    Result<SkuRealtimeVO> getSkuRealtime(@PathVariable("skuId") Long skuId);
}
