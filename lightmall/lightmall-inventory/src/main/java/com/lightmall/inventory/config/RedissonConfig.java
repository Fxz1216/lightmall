package com.lightmall.inventory.config;

import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RedissonClient;
import org.springframework.context.annotation.Configuration;

/**
 * Redisson 配置
 *
 * <p>{@code RedissonClient} 由 {@code redisson-spring-boot-starter} 依据
 * {@code spring.data.redis.*} 自动配置,此处无需重复定义 Bean。</p>
 *
 * <p>库存预扣采用 Lua 脚本原子操作(单机 Redis 下天然原子),无需 Redisson 分布式锁。
 * {@code RedisConstants.LOCK_STOCK}(lm:lock:stock:{skuId})可在需要强一致补偿
 * (如多节点缓存重建、对账修复)时通过 {@code redissonClient.getLock(...)} 使用。</p>
 */
@Slf4j
@Configuration
public class RedissonConfig {

    // RedissonClient 由 starter 自动注入,此处仅作配置占位与文档说明
    // 如需显式使用,在业务类中注入 RedissonClient 即可
    @SuppressWarnings("unused")
    private RedissonClient redissonClient;
}
