package com.lightmall.coupon.constant;

/**
 * 优惠券业务常量
 *
 * <p>集中定义优惠券类型、用户券状态、模板状态等枚举值,避免业务代码中出现魔法数字。</p>
 */
public final class CouponConstants {

    private CouponConstants() {}

    /* ============ 优惠券模板类型 ============ */
    /** 满减券 */
    public static final int TYPE_FULL_REDUCTION = 1;
    /** 折扣券 */
    public static final int TYPE_DISCOUNT = 2;
    /** 直减券 */
    public static final int TYPE_DIRECT = 3;

    /* ============ 优惠券模板状态 ============ */
    /** 模板启用 */
    public static final int TEMPLATE_STATUS_ENABLE = 1;

    /* ============ 用户券状态 ============ */
    /** 未使用 */
    public static final int USER_COUPON_UNUSED = 0;
    /** 已使用 */
    public static final int USER_COUPON_USED = 1;
    /** 已过期 */
    public static final int USER_COUPON_EXPIRED = 2;
    /** 已锁定(下单占位) */
    public static final int USER_COUPON_LOCKED = 3;

    /* ============ Lua 脚本返回值 ============ */
    /** 库存 key 不存在(未预热) */
    public static final long LUA_STOCK_KEY_MISSING = -2L;
    /** 库存不足 */
    public static final long LUA_STOCK_INSUFFICIENT = -1L;
    /** 扣减成功 */
    public static final long LUA_STOCK_DEDUCT_SUCCESS = 1L;
}
