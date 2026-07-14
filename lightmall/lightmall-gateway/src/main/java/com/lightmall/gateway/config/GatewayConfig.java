package com.lightmall.gateway.config;

import com.lightmall.common.id.SnowflakeConfig;
import com.lightmall.common.jwt.JwtProperties;
import com.lightmall.common.jwt.JwtUtil;
import com.lightmall.common.redis.RedisConfig;
import com.lightmall.common.redis.RedisService;
import com.lightmall.gateway.filter.JwtAuthFilter;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.core.env.Environment;

import java.util.Collections;
import java.util.List;

/**
 * 网关配置类
 *
 * <p>注册 JwtUtil Bean(网关需要校验 Token),并装配 JwtAuthFilter。
 * 通过 @Import 手动引入 common 模块的 Redis/JWT/Snowflake 配置,
 * 避免 @EnableLightMallCommon 中的 MVC 相关组件(GlobalExceptionHandler)在 WebFlux 环境报错。</p>
 */
@Configuration
@Import({RedisConfig.class, RedisService.class, JwtProperties.class, SnowflakeConfig.class})
public class GatewayConfig {

    /**
     * 注册 JWT 鉴权全局过滤器(最高优先级,在路由转发前执行)
     */
    @Bean
    public GlobalFilter jwtAuthFilter(JwtUtil jwtUtil, RedisService redisService,
                                      org.springframework.core.env.Environment env) {
        // 用 Binder 从 Environment 绑定 YAML 列表(@Value 无法解析 YAML 列表占位符)
        List<String> whiteList = Binder.get(env)
                .bind("lightmall.gateway.white-list", Bindable.listOf(String.class))
                .orElse(Collections.emptyList());
        return new JwtAuthFilter(jwtUtil, redisService, env, whiteList);
    }
}
