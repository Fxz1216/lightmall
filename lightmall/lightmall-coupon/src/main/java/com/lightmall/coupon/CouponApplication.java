package com.lightmall.coupon;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * LightMall 优惠券服务启动类
 *
 * <p>职责:优惠券模板展示 / 领取(Lua 原子防超领) / 我的券查询 / 下单可用券计算 / 券锁定与核销</p>
 */
@SpringBootApplication
@EnableDiscoveryClient
@EnableFeignClients
@EnableAsync
@EnableScheduling
@MapperScan("com.lightmall.coupon.mapper")
public class CouponApplication {

    public static void main(String[] args) {
        SpringApplication.run(CouponApplication.class, args);
        System.out.println("""

                ====================================================
                  LightMall Coupon Service Started Successfully
                  端口: 8085  |  优惠券服务: 领取/核销/锁定/计算
                ====================================================
                """);
    }
}
