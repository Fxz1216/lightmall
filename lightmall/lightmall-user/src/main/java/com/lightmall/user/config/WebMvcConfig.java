package com.lightmall.user.config;

import com.lightmall.user.interceptor.JwtInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web MVC 配置
 *
 * <p>注册 JWT 拦截器,拦截 /user/** 与 /admin/** 下所有请求,白名单路径放行。</p>
 */
@Configuration
@RequiredArgsConstructor
public class WebMvcConfig implements WebMvcConfigurer {

    private final JwtInterceptor jwtInterceptor;

    /** 白名单:无需登录即可访问 */
    private static final String[] WHITELIST = {
            "/user/register",
            "/user/sms/send",
            "/user/login/**",
            "/user/token/refresh",
            "/admin/login"
    };

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(jwtInterceptor)
                .addPathPatterns("/user/**", "/admin/**")
                .excludePathPatterns(WHITELIST);
    }
}
