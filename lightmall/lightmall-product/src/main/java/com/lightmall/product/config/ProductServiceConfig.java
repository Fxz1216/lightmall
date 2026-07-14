package com.lightmall.product.config;

import com.lightmall.common.config.EnableLightMallCommon;
import org.springframework.context.annotation.Configuration;

/**
 * 商品服务公共配置
 *
 * <p>通过 {@link EnableLightMallCommon} 一键引入 LightMall 公共组件:
 * 全局异常处理、Redis 服务、JWT、雪花 ID 生成器、MyBatis-Plus 审计字段自动填充等。</p>
 */
@Configuration
@EnableLightMallCommon
public class ProductServiceConfig {
}
