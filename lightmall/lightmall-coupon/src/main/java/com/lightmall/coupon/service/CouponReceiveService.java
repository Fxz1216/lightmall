package com.lightmall.coupon.service;

/**
 * 优惠券领取服务
 *
 * <p>核心流程:模板校验 → 用户限领校验 → Redis Lua 原子扣减库存 → 落库用户券 → 回写模板已领数。</p>
 */
public interface CouponReceiveService {

    /**
     * 领取优惠券
     *
     * @param userId     用户 ID
     * @param templateId 优惠券模板 ID
     */
    void receive(Long userId, Long templateId);
}
