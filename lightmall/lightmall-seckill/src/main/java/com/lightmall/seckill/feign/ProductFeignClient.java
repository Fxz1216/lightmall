package com.lightmall.seckill.feign;

import com.lightmall.common.result.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.Map;

/** 商品服务 Feign 客户端 - 查 SKU 实时信息 */
@FeignClient(name = "lightmall-product", contextId = "seckillProductFeign")
public interface ProductFeignClient {

    @GetMapping("/api/v1/product/sku/{skuId}/realtime")
    Result<Map<String, Object>> getSkuRealtime(@PathVariable("skuId") Long skuId);
}
