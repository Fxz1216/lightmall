package com.lightmall.order.interceptor;

import com.lightmall.common.context.UserContext;
import com.lightmall.common.jwt.JwtUtil;
import com.lightmall.common.redis.RedisConstants;
import com.lightmall.common.redis.RedisService;
import com.lightmall.common.result.Result;
import com.lightmall.common.util.JsonUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;

/**
 * JWT 鉴权拦截器
 *
 * <p>从 Authorization Header 提取 Bearer Token,校验有效性 + Redis 黑名单,
 * 通过后注入 {@link UserContext},失败返回 401 JSON。</p>
 *
 * <p>与 coupon-service 保持一致的鉴权实现。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtInterceptor implements HandlerInterceptor {

    private final JwtUtil jwtUtil;
    private final RedisService redisService;

    private static final String BEARER_PREFIX = "Bearer ";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws IOException {
        // 1. 提取 Authorization 头
        String auth = request.getHeader("Authorization");
        if (auth == null || !auth.startsWith(BEARER_PREFIX)) {
            return writeUnauthorized(response);
        }
        String token = auth.substring(BEARER_PREFIX.length()).trim();

        // 2. 校验 Token 是否有效
        if (!jwtUtil.validateToken(token)) {
            return writeUnauthorized(response);
        }

        // 3. 校验黑名单(已退出登录的 Token)
        if (Boolean.TRUE.equals(redisService.hasKey(RedisConstants.TOKEN_BLACKLIST + token))) {
            log.debug("[JWT] Token 已在黑名单中");
            return writeUnauthorized(response);
        }

        // 4. 注入用户上下文
        Long userId = jwtUtil.getUserId(token);
        if (userId == null) {
            return writeUnauthorized(response);
        }
        UserContext.setUserId(userId);
        UserContext.setNickname(jwtUtil.getNickname(token));
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        // 清理 ThreadLocal,防止内存泄漏
        UserContext.clear();
    }

    /** 写 401 JSON 响应 */
    private boolean writeUnauthorized(HttpServletResponse response) throws IOException {
        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        Result<Void> result = Result.fail(401, "未登录或登录已过期");
        response.getWriter().write(JsonUtils.toJson(result));
        return false;
    }
}
