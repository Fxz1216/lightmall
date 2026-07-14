package com.lightmall.inventory.config;

import com.lightmall.common.config.EnableLightMallCommon;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;

/**
 * 库存服务公共配置
 *
 * <p>通过 {@link EnableLightMallCommon} 一键引入 common 模块组件:
 * <ul>
 *   <li>{@code GlobalExceptionHandler} 全局异常处理</li>
 *   <li>{@code RedisConfig} / {@code RedisService} Redis 配置与服务</li>
 *   <li>{@code SnowflakeConfig} 雪花 ID 生成器(worker-id=7)</li>
 *   <li>{@code AutoFillMetaObjectHandler} MyBatis-Plus 审计字段自动填充</li>
 * </ul>
 * </p>
 */
@Slf4j
@Configuration
@EnableLightMallCommon
public class InventoryServiceConfig {
}
