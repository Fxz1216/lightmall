package com.lightmall.common.util;

/**
 * 接口签名工具
 *
 * <p>用于秒杀等关键接口的请求签名校验(对应接口文档 12.2 节)。</p>
 *
 * <p>签名规则:MD5(body + timestamp + secret),其中:
 * <ul>
 *   <li>body:请求体原文(空则空串)</li>
 *   <li>timestamp:毫秒时间戳(Header X-Timestamp)</li>
 *   <li>secret:服务端与客户端共享的密钥</li>
 * </ul>
 * </p>
 */
public final class SignUtils {

    private SignUtils() {}

    /**
     * 生成签名
     *
     * @param body      请求体
     * @param timestamp 时间戳
     * @param secret    密钥
     * @return 32 位小写 MD5
     */
    public static String sign(String body, long timestamp, String secret) {
        String raw = (body == null ? "" : body) + timestamp + secret;
        return Md5Utils.md5Hex(raw);
    }

    /**
     * 校验签名
     *
     * @param body      请求体
     * @param timestamp 时间戳
     * @param secret    密钥
     * @param sign      客户端传来的签名
     * @return 是否匹配
     */
    public static boolean verify(String body, long timestamp, String secret, String sign) {
        if (sign == null || sign.isEmpty()) {
            return false;
        }
        return sign.equals(sign(body, timestamp, secret));
    }
}
