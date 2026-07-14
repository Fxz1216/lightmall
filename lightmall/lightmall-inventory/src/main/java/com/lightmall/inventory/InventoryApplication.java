package com.lightmall.inventory;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * LightMall 库存服务启动类
 *
 * <p>职责: 库存查询 / 预扣(Lua 原子) / 回滚 / 确认(支付成功后 DB 落库)</p>
 *
 * <p>主要被 order-service 和 seckill-service 通过 Feign 内部调用,
 * 不对外暴露 HTTP 网关路由(仅服务间调用)。</p>
 */
@SpringBootApplication
@EnableDiscoveryClient
@EnableFeignClients
@MapperScan("com.lightmall.inventory.mapper")
public class InventoryApplication {

    public static void main(String[] args) {
        SpringApplication.run(InventoryApplication.class, args);
        System.out.println("""

                ====================================================
                  LightMall Inventory Service Started Successfully
                  端口: 8087  |  库存服务: 查询/预扣/回滚/确认
                ====================================================
                """);
    }
}
