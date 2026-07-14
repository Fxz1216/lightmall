package com.lightmall.user.config;

import com.lightmall.common.config.EnableLightMallCommon;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;

/**
 * 用户服务公共配置
 *
 * <p>通过 {@link EnableLightMallCommon} 一键引入 common 模块组件:
 * <ul>
 *   <li>{@code GlobalExceptionHandler} 全局异常处理</li>
 *   <li>{@code RedisConfig} / {@code RedisService} Redis 配置与服务</li>
 *   <li>{@code JwtProperties}(内部 {@code @Bean jwtUtil()})JWT 工具</li>
 *   <li>{@code SnowflakeConfig} 雪花 ID 生成器</li>
 *   <li>{@code AutoFillMetaObjectHandler} MyBatis-Plus 审计字段自动填充</li>
 * </ul>
 * </p>
 *
 * <p>说明: common 模块的 {@code JwtUtil} 未标注 {@code @Component},
 * 而是由 {@code JwtProperties} 以 {@code @Bean} 方式创建(secret 从
 * application.yml {@code lightmall.jwt.secret} 注入)。因 {@code UserApplication}
 * 未标注 {@code @EnableLightMallCommon},此处统一导入所需公共 Bean,
 * 保证 {@code JwtUtil} / {@code RedisService} 等可被注入。</p>
 */
@Slf4j
@Configuration
@EnableLightMallCommon
public class UserServiceConfig {
}
