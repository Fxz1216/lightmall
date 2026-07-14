package com.lightmall.common.jwt;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import lombok.Data;

/**
 * JWT 配置
 *
 * <p>application.yml 中配置:</p>
 * <pre>
 * lightmall:
 *   jwt:
 *     secret: lightmall-jwt-secret-key-2026-please-change-in-production
 * </pre>
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "lightmall.jwt")
public class JwtProperties {

    /** JWT 签名密钥(至少 32 字节) */
    private String secret = "lightmall-jwt-secret-key-2026-please-change-in-production";

    @Bean
    public JwtUtil jwtUtil() {
        return new JwtUtil(secret);
    }
}
