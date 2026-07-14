package com.lightmall.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * LightMall API 网关启动类
 *
 * <p>职责:</p>
 * <ul>
 *   <li>统一入口,路由转发到下游微服务</li>
 *   <li>JWT 鉴权过滤器(白名单 + Token 校验 + 黑名单)</li>
 *   <li>全局跨域配置</li>
 *   <li>Sentinel 网关限流</li>
 * </ul>
 */
@SpringBootApplication
@EnableDiscoveryClient
public class GatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(GatewayApplication.class, args);
        System.out.println("""

                ====================================================
                  LightMall API Gateway Started Successfully
                  端口: 8080  |  统一入口: 路由/JWT/跨域/限流
                ====================================================
                """);
    }
}
