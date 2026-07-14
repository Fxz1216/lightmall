package com.lightmall.order.feign;

import com.lightmall.common.result.Result;
import com.lightmall.order.feign.dto.CouponLockDTO;
import com.lightmall.order.feign.vo.UsableCouponVO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * 优惠券服务 Feign 客户端
 *
 * <p>调用 lightmall-coupon 查询可用券、锁定/释放券。URL 路径带 /api/v1 前缀。</p>
 */
@FeignClient(name = "lightmall-coupon")
public interface CouponFeignClient {

    /**
     * 查询当前用户下单可用优惠券列表(实时计算优惠金额)
     *
     * @param amount 订单总金额(分)
     * @return 可用券列表
     */
    @GetMapping("/api/v1/coupon/usable")
    Result<List<UsableCouponVO>> getUsableCoupons(@RequestParam("amount") Integer amount);

    /**
     * 锁定优惠券(下单成功后调用,防券被其他订单重复使用)
     *
     * @param dto 锁定请求
     * @return 是否成功
     */
    @PostMapping("/api/v1/coupon/lock")
    Result<Boolean> lockCoupon(@RequestBody CouponLockDTO dto);

    /**
     * 释放优惠券(订单取消/超时关单时调用)
     *
     * @param dto 释放请求
     * @return 是否成功
     */
    @PostMapping("/api/v1/coupon/unlock")
    Result<Boolean> unlockCoupon(@RequestBody CouponLockDTO dto);
}
