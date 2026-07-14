package com.lightmall.seckill.feign;

import com.lightmall.common.result.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.Map;

/** 订单服务 Feign 客户端 - 异步建单 */
@FeignClient(name = "lightmall-order", contextId = "seckillOrderFeign")
public interface OrderFeignClient {

    /** 秒杀专用建单接口 */
    @PostMapping("/api/v1/order/seckill/submit")
    Result<Map<String, Object>> submitSeckillOrder(@RequestBody Map<String, Object> body);
}
