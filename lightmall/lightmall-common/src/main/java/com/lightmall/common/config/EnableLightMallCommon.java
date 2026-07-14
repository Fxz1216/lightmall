package com.lightmall.common.config;

import com.lightmall.common.exception.GlobalExceptionHandler;
import com.lightmall.common.id.SnowflakeConfig;
import com.lightmall.common.jwt.JwtProperties;
import com.lightmall.common.base.AutoFillMetaObjectHandler;
import com.lightmall.common.redis.RedisConfig;
import com.lightmall.common.redis.RedisService;
import org.springframework.context.annotation.Import;

import java.lang.annotation.*;

/**
 * 引入 LightMall 公共组件
 *
 * <p>各微服务在 Application 类上使用 @EnableLightMallCommon 即可一键引入:
 * <ul>
 *   <li>{@link GlobalExceptionHandler} 全局异常处理</li>
 *   <li>{@link RedisConfig} / {@link RedisService} Redis 配置与服务</li>
 *   <li>{@link JwtProperties} JWT 工具</li>
 *   <li>{@link SnowflakeConfig} 雪花 ID 生成器</li>
 *   <li>{@link AutoFillMetaObjectHandler} MyBatis-Plus 审计字段自动填充</li>
 * </ul>
 * </p>
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Import({
        GlobalExceptionHandler.class,
        RedisConfig.class,
        RedisService.class,
        JwtProperties.class,
        SnowflakeConfig.class,
        AutoFillMetaObjectHandler.class,
        JacksonConfig.class
})
public @interface EnableLightMallCommon {
}
