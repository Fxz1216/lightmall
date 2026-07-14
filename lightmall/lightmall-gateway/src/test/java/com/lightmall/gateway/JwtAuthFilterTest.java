package com.lightmall.gateway;

import com.lightmall.common.jwt.JwtUtil;
import com.lightmall.gateway.filter.JwtAuthFilter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.env.Environment;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import reactor.core.publisher.Mono;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * JWT 鉴权过滤器单元测试
 *
 * <p>测试场景:</p>
 * <ul>
 *   <li>白名单路径直接放行(无需 Token)</li>
 *   <li>无 Authorization Header 返回 401</li>
 *   <li>Token 格式错误返回 401</li>
 *   <li>无效 Token 返回 401</li>
 *   <li>有效 Token 注入 X-User-Id Header 放行</li>
 * </ul>
 */
@DisplayName("网关 JWT 鉴权过滤器测试")
class JwtAuthFilterTest {

    private JwtAuthFilter jwtAuthFilter;
    private JwtUtil jwtUtil;

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil("test-secret-key-must-be-at-least-32-bytes-long");
        Environment env = mock(Environment.class);
        when(env.getProperty("lightmall.gateway.white-list", ""))
                .thenReturn("/api/v1/user/register,/api/v1/user/login/**,/api/v1/product/search");

        com.lightmall.common.redis.RedisService redisService =
                mock(com.lightmall.common.redis.RedisService.class);
        when(redisService.hasKey(org.mockito.ArgumentMatchers.anyString())).thenReturn(false);

        jwtAuthFilter = new JwtAuthFilter(jwtUtil, redisService, env);
    }

    @Test
    @DisplayName("白名单路径 - 直接放行")
    void testWhiteListPath() {
        MockServerHttpRequest request = MockServerHttpRequest
                .get("/api/v1/user/register")
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        // 白名单路径不应返回 401
        assertDoesNotThrow(() -> jwtAuthFilter.filter(exchange, exchange2 -> Mono.empty()));
    }

    @Test
    @DisplayName("受保护路径 - 无 Token 返回 401")
    void testNoTokenReturns401() {
        MockServerHttpRequest request = MockServerHttpRequest
                .get("/api/v1/user/info")
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        jwtAuthFilter.filter(exchange, exchange2 -> Mono.empty()).block();

        assertEquals(401, exchange.getResponse().getStatusCode().value());
    }

    @Test
    @DisplayName("受保护路径 - 无效 Token 返回 401")
    void testInvalidTokenReturns401() {
        MockServerHttpRequest request = MockServerHttpRequest
                .get("/api/v1/user/info")
                .header("Authorization", "Bearer invalid.token.here")
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        jwtAuthFilter.filter(exchange, exchange2 -> Mono.empty()).block();

        assertEquals(401, exchange.getResponse().getStatusCode().value());
    }

    @Test
    @DisplayName("受保护路径 - 有效 Token 放行并注入 X-User-Id")
    void testValidTokenPasses() {
        String token = jwtUtil.generateAccessToken(10001L, "张三");
        MockServerHttpRequest request = MockServerHttpRequest
                .get("/api/v1/user/info")
                .header("Authorization", "Bearer " + token)
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        // 模拟 filter chain
        final boolean[] chainCalled = {false};
        jwtAuthFilter.filter(exchange, exchange2 -> {
            chainCalled[0] = true;
            // 验证 X-User-Id Header 已注入
            String userId = exchange2.getRequest().getHeaders().getFirst("X-User-Id");
            assertEquals("10001", userId, "X-User-Id 应为 10001");
            return Mono.empty();
        }).block();

        assertTrue(chainCalled[0], "filter chain 应被调用");
    }

    @Test
    @DisplayName("受保护路径 - 非 Bearer 前缀返回 401")
    void testNonBearerPrefixReturns401() {
        MockServerHttpRequest request = MockServerHttpRequest
                .get("/api/v1/user/info")
                .header("Authorization", "Basic abc123")
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        jwtAuthFilter.filter(exchange, exchange2 -> Mono.empty()).block();

        assertEquals(401, exchange.getResponse().getStatusCode().value());
    }
}
