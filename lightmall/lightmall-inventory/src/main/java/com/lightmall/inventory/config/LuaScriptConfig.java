package com.lightmall.inventory.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.script.DefaultRedisScript;

/**
 * Lua 脚本配置
 *
 * <p>加载 {@code resources/lua/stock_deduct.lua} 并注册为 Bean,
 * 供 {@code StockDeductServiceImpl} 执行原子预扣。</p>
 */
@Configuration
public class LuaScriptConfig {

    /**
     * 库存预扣 Lua 脚本
     *
     * <p>返回值类型 Long,取值:
     * {@code 1}=成功, {@code -1}=库存不足, {@code -2}=库存未预热</p>
     */
    @Bean
    public DefaultRedisScript<Long> stockDeductScript() {
        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setScriptSource(new org.springframework.scripting.support.ResourceScriptSource(
                new ClassPathResource("lua/stock_deduct.lua")));
        script.setResultType(Long.class);
        return script;
    }
}
