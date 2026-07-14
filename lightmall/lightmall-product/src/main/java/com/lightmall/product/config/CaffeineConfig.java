package com.lightmall.product.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.CacheManager;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Caffeine 本地缓存配置
 *
 * <p>作为 @Cacheable 的底层 CacheManager,用于商品详情等热点数据的本地缓存(1min TTL)。</p>
 *
 * <p>说明:本模块显式定义 CaffeineCacheManager 作为主 CacheManager,
 * Spring Boot 的 RedisCacheManager 自动配置因 @ConditionalOnMissingBean 而让位。
 * Redis 缓存则通过 RedisService 编程式使用,与本地缓存形成多级缓存。</p>
 */
@Configuration
public class CaffeineConfig {

    /** 商品详情本地缓存名 */
    public static final String PRODUCT_DETAIL_CACHE = "product-detail";

    @Bean
    public CacheManager cacheManager() {
        CaffeineCacheManager manager = new CaffeineCacheManager();
        // 默认缓存规格:写入后 1 分钟过期,初始容量 100,最大 10000 条
        manager.setCaffeine(Caffeine.newBuilder()
                .expireAfterWrite(60, TimeUnit.SECONDS)
                .initialCapacity(100)
                .maximumSize(10_000));
        // 显式预注册商品详情缓存
        manager.setCacheNames(List.of(PRODUCT_DETAIL_CACHE));
        return manager;
    }
}
