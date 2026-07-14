package com.lightmall.payment.feign;

import com.lightmall.common.result.Result;
import com.lightmall.payment.feign.vo.OrderAmountVO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.Map;

/** 订单服务 Feign 客户端 */
@FeignClient(name = "lightmall-order", contextId = "orderFeign")
public interface OrderFeignClient {

    /** 获取订单详情(包含支付金额) */
    @GetMapping("/api/v1/order/{orderNo}")
    Result<OrderAmountVO> getOrderAmount(@PathVariable("orderNo") String orderNo);

    /** 通知订单支付成功 */
    @PutMapping("/api/v1/order/{orderNo}/pay-callback")
    Result<Void> notifyPaySuccess(@PathVariable("orderNo") String orderNo, @RequestBody Map<String, Object> body);

    /** 通知订单退款 */
    @PutMapping("/api/v1/order/{orderNo}/refund-callback")
    Result<Void> notifyRefund(@PathVariable("orderNo") String orderNo, @RequestBody Map<String, Object> body);
}
