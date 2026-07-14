package com.lightmall.order;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * LightMall 订单服务启动类
 *
 * <p>提供购物车、下单核心链路、订单状态机、超时自动关单等能力。</p>
 *
 * <p>核心注解说明:
 * <ul>
 *   <li>{@code @EnableDiscoveryClient} 注册到 Nacos,供网关与其他服务发现</li>
 *   <li>{@code @EnableFeignClients} 启用 Feign,调用 product/coupon/inventory 服务</li>
 *   <li>{@code @EnableAsync} 启用异步,下单后异步发站内信/加积分</li>
 *   <li>{@code @EnableScheduling} 启用定时任务,扫描超时未支付订单自动关单</li>
 * </ul>
 * </p>
 */
@SpringBootApplication
@EnableDiscoveryClient
@EnableFeignClients
@EnableAsync
@EnableScheduling
@MapperScan("com.lightmall.order.mapper")
public class OrderApplication {
    public static void main(String[] args) {
        SpringApplication.run(OrderApplication.class, args);
        System.out.println("\n====================================================\n" +
                "  LightMall Order Service Started (port 8083)\n" +
                "  购物车 / 下单核心链路 / 状态机 / 超时关单\n" +
                "====================================================\n");
    }
}
