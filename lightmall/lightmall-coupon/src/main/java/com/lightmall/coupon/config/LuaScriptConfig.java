package com.lightmall.coupon.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.scripting.support.ResourceScriptSource;

/**
 * Lua 脚本配置
 *
 * <p>加载 classpath:lua/coupon_deduct.lua 为 {@link DefaultRedisScript},
 * 供 {@code CouponReceiveService} 执行优惠券库存原子扣减。</p>
 */
@Slf4j
@Configuration
@RequiredArgsConstructor
public class LuaScriptConfig {

    @Bean("couponDeductScript")
    public DefaultRedisScript<Long> couponDeductScript() {
        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setScriptSource(new ResourceScriptSource(new ClassPathResource("lua/coupon_deduct.lua")));
        script.setResultType(Long.class);
        log.info("[Lua] 优惠券库存扣减脚本加载完成");
        return script;
    }
}
