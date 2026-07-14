package com.lightmall.gateway.filter;

import com.lightmall.common.jwt.JwtUtil;
import com.lightmall.common.redis.RedisConstants;
import com.lightmall.common.redis.RedisService;
import com.lightmall.gateway.handler.GatewayResponseHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.List;

/**
 * JWT 鉴权全局过滤器
 *
 * <p>处理流程:</p>
 * <ol>
 *   <li>白名单路径直接放行</li>
 *   <li>从 Authorization Header 提取 Bearer Token</li>
 *   <li>校验 Token 有效性(JwtUtil.validateToken)</li>
 *   <li>校验 Token 是否在黑名单中(退出登录后加入黑名单)</li>
 *   <li>通过: 注入 X-User-Id Header 透传给下游服务</li>
 *   <li>失败: 返回 401 JSON 错误响应</li>
 * </ol>
 *
 * <p>白名单配置在 application.yml 的 lightmall.gateway.white-list 中。</p>
 */
@Slf4j
@RequiredArgsConstructor
public class JwtAuthFilter implements GlobalFilter, Ordered {

    private final JwtUtil jwtUtil;
    private final RedisService redisService;
    private final Environment env;
    private final List<String> whiteList;

    private final AntPathMatcher pathMatcher = new AntPathMatcher();

    /**
     * 构造函数: 白名单列表由 GatewayConfig 通过 Binder 从 YAML 绑定后传入
     */
    public JwtAuthFilter(JwtUtil jwtUtil, RedisService redisService, Environment env,
                         List<String> whiteList) {
        this.jwtUtil = jwtUtil;
        this.redisService = redisService;
        this.env = env;
        this.whiteList = whiteList != null ? whiteList : java.util.Collections.emptyList();
    }

    @Override
    public int getOrder() {
        // 最高优先级,确保在路由转发前执行
        return -100;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();

        // 1. 白名单检查
        if (isWhiteListed(path)) {
            return chain.filter(exchange);
        }

        // 2. 提取 Authorization Header
        String authHeader = request.getHeaders().getFirst("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            log.debug("[GATEWAY] 401 未携带 Token: {}", path);
            return GatewayResponseHandler.writeUnauthorized(exchange, "未登录或登录已过期");
        }

        String token = authHeader.substring(7);

        // 3. 校验 Token 有效性
        if (!jwtUtil.validateToken(token)) {
            log.debug("[GATEWAY] 401 Token 无效: {}", path);
            return GatewayResponseHandler.writeUnauthorized(exchange, "登录已过期,请重新登录");
        }

        // 4. 校验黑名单(退出登录后 Token 被加入黑名单)
        String blacklistKey = RedisConstants.TOKEN_BLACKLIST + token;
        if (Boolean.TRUE.equals(redisService.hasKey(blacklistKey))) {
            log.debug("[GATEWAY] 401 Token 已退出登录: {}", path);
            return GatewayResponseHandler.writeUnauthorized(exchange, "登录已失效,请重新登录");
        }

        // 5. 提取 userId,注入 X-User-Id Header 透传下游
        Long userId = jwtUtil.getUserId(token);
        if (userId == null) {
            return GatewayResponseHandler.writeUnauthorized(exchange, "Token 信息异常");
        }

        ServerHttpRequest mutatedRequest = request.mutate()
                .header("X-User-Id", String.valueOf(userId))
                .build();

        log.debug("[GATEWAY] 200 userId={} path={}", userId, path);
        return chain.filter(exchange.mutate().request(mutatedRequest).build());
    }

    /**
     * 检查路径是否在白名单中(支持 Ant 风径通配符)
     */
    private boolean isWhiteListed(String path) {
        for (String pattern : whiteList) {
            if (pathMatcher.match(pattern, path)) {
                return true;
            }
        }
        return false;
    }
}
