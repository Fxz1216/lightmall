package com.lightmall.common.jwt;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * JWT 工具类
 *
 * <p>双 Token 机制:
 * <ul>
 *   <li>Access Token:有效期 2h,每次请求携带</li>
 *   <li>Refresh Token:有效期 7d,存 Redis,用于无感续期</li>
 * </ul>
 * </p>
 */
@Slf4j
public class JwtUtil {

    /** Access Token 默认有效期 7 天(毫秒) —— 演示用 */
    public static final long ACCESS_TOKEN_EXPIRE = 7 * 24 * 60 * 60 * 1000L;

    /** Refresh Token 默认有效期 7 天(毫秒) */
    public static final long REFRESH_TOKEN_EXPIRE = 7 * 24 * 60 * 60 * 1000L;

    private final SecretKey key;

    public JwtUtil(String secret) {
        // 密钥至少 32 字节(HS256 要求)
        byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < 32) {
            byte[] padded = new byte[32];
            System.arraycopy(keyBytes, 0, padded, 0, keyBytes.length);
            keyBytes = padded;
        }
        this.key = Keys.hmacShaKeyFor(keyBytes);
    }

    /**
     * 生成 Access Token
     *
     * @param userId   用户 ID
     * @param nickname 昵称(可选)
     * @return JWT 字符串
     */
    public String generateAccessToken(Long userId, String nickname) {
        return generateToken(userId, nickname, "ACCESS", ACCESS_TOKEN_EXPIRE);
    }

    /**
     * 生成 Refresh Token
     */
    public String generateRefreshToken(Long userId, String nickname) {
        return generateToken(userId, nickname, "REFRESH", REFRESH_TOKEN_EXPIRE);
    }

    private String generateToken(Long userId, String nickname, String tokenType, long expireMillis) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", userId);
        claims.put("nickname", nickname == null ? "" : nickname);
        claims.put("type", tokenType);
        Date now = new Date();
        Date expiration = new Date(now.getTime() + expireMillis);
        return Jwts.builder()
                .claims(claims)
                .subject(String.valueOf(userId))
                .issuedAt(now)
                .expiration(expiration)
                .signWith(key)
                .compact();
    }

    /**
     * 解析 Token,失败返回 null
     */
    public Claims parseToken(String token) {
        try {
            return Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (Exception e) {
            log.debug("[JWT 解析失败] {}", e.getMessage());
            return null;
        }
    }

    /**
     * 校验 Token 是否有效
     */
    public boolean validateToken(String token) {
        Claims claims = parseToken(token);
        return claims != null && claims.getExpiration().after(new Date());
    }

    /**
     * 从 Token 提取用户 ID
     */
    public Long getUserId(String token) {
        Claims claims = parseToken(token);
        if (claims == null) return null;
        Object userId = claims.get("userId");
        if (userId instanceof Number) {
            return ((Number) userId).longValue();
        }
        return userId == null ? null : Long.valueOf(userId.toString());
    }

    /**
     * 从 Token 提取 Token 类型
     */
    public String getTokenType(String token) {
        Claims claims = parseToken(token);
        return claims == null ? null : (String) claims.get("type");
    }

    /**
     * 从 Token 提取昵称
     */
    public String getNickname(String token) {
        Claims claims = parseToken(token);
        return claims == null ? null : (String) claims.get("nickname");
    }

    /**
     * Access Token 有效期(秒)
     */
    public long getAccessTokenTtl() {
        return ACCESS_TOKEN_EXPIRE / 1000;
    }

    /**
     * Refresh Token 有效期(秒)
     */
    public long getRefreshTokenTtl() {
        return REFRESH_TOKEN_EXPIRE / 1000;
    }

    /**
     * 获取 Token 剩余有效期(秒),解析失败返回 null
     */
    public Long getRemainingExpiration(String token) {
        Claims claims = parseToken(token);
        if (claims == null || claims.getExpiration() == null) return null;
        long remaining = claims.getExpiration().getTime() - System.currentTimeMillis();
        return remaining > 0 ? remaining / 1000 : 0L;
    }
}
