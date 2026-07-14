package com.lightmall.common.redis;

/**
 * Redis Key 常量定义
 *
 * <p>命名规范:{项目}:{模块}:{业务}:{标识}</p>
 * <p>对应表结构设计文档 9.2 节</p>
 */
public final class RedisConstants {

    private RedisConstants() {}

    /** 项目前缀 */
    public static final String PREFIX = "lm:";

    /* ============ 用户模块 ============ */
    /** 短信验证码 lm:user:sms:{phone}:{scene} */
    public static final String USER_SMS_CODE = PREFIX + "user:sms:";
    /** Refresh Token lm:user:token:{userId} */
    public static final String USER_REFRESH_TOKEN = PREFIX + "user:token:";
    /** Token 黑名单 lm:blacklist:token:{tokenId} */
    public static final String TOKEN_BLACKLIST = PREFIX + "blacklist:token:";
    /** 接口限流计数器 lm:limit:api:{userId}:{api} */
    public static final String API_LIMIT = PREFIX + "limit:api:";
    /** Nonce 防重放 lm:nonce:{nonce} */
    public static final String NONCE = PREFIX + "nonce:";

    /* ============ 商品模块 ============ */
    /** 商品基本信息 lm:product:info:{spuId} */
    public static final String PRODUCT_INFO = PREFIX + "product:info:";
    /** SKU 信息 lm:product:sku:{skuId} */
    public static final String PRODUCT_SKU = PREFIX + "product:sku:";
    /** 库存数量 lm:product:stock:{skuId} */
    public static final String PRODUCT_STOCK = PREFIX + "product:stock:";
    /** 热门商品 lm:product:hot:list */
    public static final String PRODUCT_HOT_LIST = PREFIX + "product:hot:list";
    /** 分类树 lm:category:tree */
    public static final String CATEGORY_TREE = PREFIX + "category:tree";
    /** 商品搜索结果 lm:product:search:{md5} */
    public static final String PRODUCT_SEARCH = PREFIX + "product:search:";

    /* ============ 购物车/订单 ============ */
    /** 购物车 lm:user:cart:{userId} */
    public static final String USER_CART = PREFIX + "user:cart:";
    /** 订单状态缓存 lm:order:status:{orderNo} */
    public static final String ORDER_STATUS = PREFIX + "order:status:";
    /** 订单幂等 lm:order:idempotent:{userId}:{cartIdsHash} */
    public static final String ORDER_IDEMPOTENT = PREFIX + "order:idempotent:";
    /** 订单分布式锁 lm:lock:order:{orderId} */
    public static final String LOCK_ORDER = PREFIX + "lock:order:";
    /** 库存分布式锁 lm:lock:stock:{skuId} */
    public static final String LOCK_STOCK = PREFIX + "lock:stock:";

    /* ============ 优惠券 ============ */
    /** 优惠券剩余量 lm:coupon:stock:{templateId} */
    public static final String COUPON_STOCK = PREFIX + "coupon:stock:";
    /** 优惠券分布式锁 lm:lock:coupon:{templateId}:{userId} */
    public static final String LOCK_COUPON = PREFIX + "lock:coupon:";

    /* ============ 秒杀 ============ */
    /** 秒杀库存 lm:seckill:stock:{seckillId}:{skuId} */
    public static final String SECKILL_STOCK = PREFIX + "seckill:stock:";
    /** 用户秒杀记录 lm:seckill:user:{seckillId}:{userId} */
    public static final String SECKILL_USER = PREFIX + "seckill:user:";
    /** 秒杀订单防重 lm:seckill:order:{skuId}:{userId} */
    public static final String SECKILL_ORDER = PREFIX + "seckill:order:";
    /** 秒杀动态路径 lm:seckill:path:{seckillId}:{userId} */
    public static final String SECKILL_PATH = PREFIX + "seckill:path:";
    /** 秒杀订单占位 lm:seckill:pending:{orderNo} */
    public static final String SECKILL_PENDING = PREFIX + "seckill:pending:";
    /** 秒杀场次列表缓存 lm:seckill:sessions */
    public static final String SECKILL_SESSIONS = PREFIX + "seckill:sessions";
    /** 秒杀商品列表 lm:seckill:products:{sessionId} */
    public static final String SECKILL_PRODUCTS = PREFIX + "seckill:products:";

    /* ============ 通用 TTL ============ */
    public static final long TTL_SMS_CODE = 5 * 60;          // 5 分钟
    public static final long TTL_NONCE = 5 * 60;             // 5 分钟
    public static final long TTL_REFRESH_TOKEN = 7 * 24 * 3600; // 7 天
    public static final long TTL_PRODUCT_INFO = 10 * 60;     // 10 分钟
    public static final long TTL_PRODUCT_SKU = 10 * 60;      // 10 分钟
    public static final long TTL_CATEGORY_TREE = 30 * 60;    // 30 分钟
    public static final long TTL_PRODUCT_SEARCH = 5 * 60;    // 5 分钟
    public static final long TTL_ORDER_STATUS = 60 * 60;     // 1 小时
    public static final long TTL_ORDER_IDEMPOTENT = 30 * 60; // 30 分钟
    public static final long TTL_SECKILL_PATH = 60;          // 60 秒
    public static final long TTL_SECKILL_USER = 24 * 3600;   // 24 小时
    public static final long TTL_SECKILL_PENDING = 10 * 60;  // 10 分钟
    public static final long TTL_SECKILL_SESSIONS = 5 * 60;  // 5 分钟
    public static final long TTL_BLACKLIST = 2 * 60 * 60;    // 2 小时
}
