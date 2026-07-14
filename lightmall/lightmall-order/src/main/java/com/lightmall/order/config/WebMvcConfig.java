package com.lightmall.order.config;

import com.lightmall.order.interceptor.JwtInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web MVC 配置
 *
 * <p>注册 JWT 拦截器,拦截 /cart/**、/order/** 与 /shop/order/** 下所有接口(均需登录)。
 * 如后续出现公开接口,可在 WHITELIST 中放行。</p>
 */
@Configuration
@RequiredArgsConstructor
public class WebMvcConfig implements WebMvcConfigurer {

    private final JwtInterceptor jwtInterceptor;

    /** 白名单:无需登录即可访问(支付/秒杀回调由内部 Feign 调用,不带 Token) */
    private static final String[] WHITELIST = {
            "/order/*/pay-callback",
            "/order/*/refund-callback",
            "/order/seckill/submit"
    };

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(jwtInterceptor)
                .addPathPatterns("/cart/**", "/order/**", "/shop/order/**")
                .excludePathPatterns(WHITELIST);
    }
}
