package com.lightmall.common.context;

/**
 * 用户上下文(基于 ThreadLocal)
 *
 * <p>JWT 鉴权拦截器解析 Token 后,将 userId 注入 ThreadLocal,
 * 业务代码通过 UserContextHolder.getUserId() 获取当前登录用户 ID。</p>
 *
 * <p>必须在请求结束时调用 clear() 清理,避免内存泄漏(由拦截器 afterCompletion 完成)。</p>
 */
public final class UserContext {

    private static final ThreadLocal<Long> USER_ID = new ThreadLocal<>();
    private static final ThreadLocal<String> NICKNAME = new ThreadLocal<>();
    private static final ThreadLocal<String> TRACE_ID = new ThreadLocal<>();

    private UserContext() {}

    public static void setUserId(Long userId) {
        USER_ID.set(userId);
    }

    public static Long getUserId() {
        return USER_ID.get();
    }

    /**
     * 获取 userId,未登录抛异常
     */
    public static Long requireUserId() {
        Long uid = USER_ID.get();
        if (uid == null) {
            throw new IllegalStateException("当前请求未登录,无法获取 userId");
        }
        return uid;
    }

    public static void setNickname(String nickname) {
        NICKNAME.set(nickname);
    }

    public static String getNickname() {
        return NICKNAME.get();
    }

    public static void setTraceId(String traceId) {
        TRACE_ID.set(traceId);
    }

    public static String getTraceId() {
        return TRACE_ID.get();
    }

    public static void clear() {
        USER_ID.remove();
        NICKNAME.remove();
        TRACE_ID.remove();
    }
}
