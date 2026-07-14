package com.lightmall.coupon.service;

/**
 * 优惠券锁定/释放/核销服务
 *
 * <p>下单时锁定券(status=3),支付成功核销(status=1),订单取消/超时释放(status=0);
 * 定时任务扫描锁定超时(默认 30 分钟)的券自动释放,防止券被长期占用。</p>
 */
public interface CouponLockService {

    /**
     * 锁定用户券(下单占位)
     *
     * @param userCouponId 用户券 ID
     * @param orderId      订单 ID
     */
    void lock(Long userCouponId, Long orderId);

    /**
     * 释放用户券(订单取消/超时)
     *
     * @param userCouponId 用户券 ID
     */
    void unlock(Long userCouponId);

    /**
     * 核销用户券(支付成功)
     *
     * @param userCouponId 用户券 ID
     * @param orderId      订单 ID(校验一致性)
     */
    void use(Long userCouponId, Long orderId);
}
