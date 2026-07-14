package com.lightmall.coupon.config;

import com.lightmall.coupon.interceptor.JwtInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web MVC 配置
 *
 * <p>注册 JWT 拦截器,拦截 /coupon/** 下需登录的接口;领券中心 /coupon/available 为公开接口放行。</p>
 */
@Configuration
@RequiredArgsConstructor
public class WebMvcConfig implements WebMvcConfigurer {

    private final JwtInterceptor jwtInterceptor;

    /** 白名单:无需登录即可访问 */
    private static final String[] WHITELIST = {
            "/coupon/available"
    };

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(jwtInterceptor)
                .addPathPatterns("/coupon/**")
                .excludePathPatterns(WHITELIST);
    }
}
