package com.lightmall.seckill.interceptor;

import com.lightmall.common.context.UserContext;
import com.lightmall.common.jwt.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 用户上下文拦截器
 *
 * <p>优先从网关透传的 X-User-Id Header 获取 userId;
 * 若不存在(如前端直连微服务绕过网关),则从 Authorization Header 解析 JWT 获取。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserContextInterceptor implements HandlerInterceptor {

    private final JwtUtil jwtUtil;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        Long userId = null;

        // 1. 优先从网关透传的 X-User-Id Header 获取
        String headerUserId = request.getHeader("X-User-Id");
        if (headerUserId != null && !headerUserId.isBlank()) {
            try {
                userId = Long.valueOf(headerUserId);
            } catch (NumberFormatException ignored) {
            }
        }

        // 2. 回退:从 Authorization Header 解析 JWT
        if (userId == null) {
            String auth = request.getHeader("Authorization");
            if (auth != null && auth.startsWith("Bearer ")) {
                String token = auth.substring(7);
                try {
                    if (jwtUtil.validateToken(token)) {
                        userId = jwtUtil.getUserId(token);
                    }
                } catch (Exception e) {
                    log.debug("[拦截器] JWT 解析失败: {}", e.getMessage());
                }
            }
        }

        if (userId == null) {
            response.setStatus(401);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":401,\"message\":\"未登录或登录已过期\",\"success\":false}");
            return false;
        }

        UserContext.setUserId(userId);
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserContext.clear();
    }
}
