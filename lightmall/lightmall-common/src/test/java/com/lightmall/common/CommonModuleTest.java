package com.lightmall.common;

import com.lightmall.common.id.SnowflakeIdWorker;
import com.lightmall.common.jwt.JwtUtil;
import com.lightmall.common.util.Md5Utils;
import com.lightmall.common.util.PasswordUtils;
import com.lightmall.common.util.SignUtils;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.*;

/**
 * LightMall Common 模块单元测试
 */
@DisplayName("Common 模块单元测试")
class CommonModuleTest {

    @Test
    @DisplayName("JWT 生成/解析/校验")
    void testJwt() {
        JwtUtil jwt = new JwtUtil("test-secret-key-must-be-at-least-32-bytes");
        String access = jwt.generateAccessToken(10001L, "张三");
        String refresh = jwt.generateRefreshToken(10001L, "张三");

        assertTrue(jwt.validateToken(access), "Access Token 应有效");
        assertEquals(10001L, jwt.getUserId(access), "userId 应为 10001");
        assertEquals("张三", jwt.getNickname(access), "nickname 应为 张三");
        assertEquals("ACCESS", jwt.getTokenType(access), "类型应为 ACCESS");
        assertEquals("REFRESH", jwt.getTokenType(refresh), "类型应为 REFRESH");

        // 篡改 Token 应校验失败
        assertFalse(jwt.validateToken(access + "x"), "篡改的 Token 应无效");
        assertNull(jwt.getUserId("invalid.token.here"), "非法 Token 解析应返回 null");
    }

    @Test
    @DisplayName("雪花算法单线程唯一性")
    void testSnowflakeSingleThread() {
        SnowflakeIdWorker worker = new SnowflakeIdWorker(1);
        Set<Long> ids = new HashSet<>();
        int count = 10000;
        for (int i = 0; i < count; i++) {
            ids.add(worker.nextId());
        }
        assertEquals(count, ids.size(), "10000 个 ID 应全部唯一");
    }

    @RepeatedTest(3)
    @DisplayName("雪花算法多线程并发唯一性")
    void testSnowflakeConcurrent() throws InterruptedException {
        SnowflakeIdWorker worker = new SnowflakeIdWorker(2);
        int threadCount = 20;
        int perThread = 1000;
        Set<Long> ids = ConcurrentHashMap.newKeySet();
        CountDownLatch latch = new CountDownLatch(threadCount);
        ExecutorService pool = Executors.newFixedThreadPool(threadCount);
        try {
            for (int t = 0; t < threadCount; t++) {
                pool.submit(() -> {
                    try {
                        for (int i = 0; i < perThread; i++) {
                            ids.add(worker.nextId());
                        }
                    } finally {
                        latch.countDown();
                    }
                });
            }
            latch.await();
            assertEquals(threadCount * perThread, ids.size(),
                    "20 线程 x 1000 = 20000 个 ID 应全部唯一");
        } finally {
            pool.shutdown();
        }
    }

    @Test
    @DisplayName("BCrypt 密码加密与校验")
    void testPassword() {
        String raw = "Abc@123456";
        String encoded = PasswordUtils.encode(raw);
        assertNotEquals(raw, encoded, "密文不应等于明文");
        assertTrue(PasswordUtils.matches(raw, encoded), "正确密码应校验通过");
        assertFalse(PasswordUtils.matches("wrong", encoded), "错误密码应校验失败");
        assertFalse(PasswordUtils.matches(null, encoded), "null 密码应校验失败");

        // 验证初始化 SQL 中的 admin 密码哈希
        String sqlHash = "$2b$10$hGZcT.4BeMMw5fz9Kj6VmeTIj2O65P3lIvtxSz7G2OWg68I2yT8H6";
        assertTrue(PasswordUtils.matches("Abc@123456", sqlHash),
                "SQL 初始化的 admin 密码哈希应能通过 Abc@123456 校验");
    }

    @Test
    @DisplayName("MD5 哈希")
    void testMd5() {
        assertEquals("d41d8cd98f00b204e9800998ecf8427e", Md5Utils.md5Hex(""), "空串 MD5 应符合标准值");
        assertEquals("900150983cd24fb0d6963f7d28e17f72", Md5Utils.md5Hex("abc"), "abc MD5 应符合标准值");
    }

    @Test
    @DisplayName("接口签名生成与校验")
    void testSign() {
        String secret = "lightmall-seckill-secret-2026";
        String body = "{\"seckillId\":1,\"quantity\":1}";
        long timestamp = 1719057600000L;
        String sign = SignUtils.sign(body, timestamp, secret);

        // 相同输入应生成相同签名(确定性)
        assertEquals(sign, SignUtils.sign(body, timestamp, secret), "相同输入签名应一致");
        assertTrue(SignUtils.verify(body, timestamp, secret, sign), "正确签名应校验通过");

        // 任何参数变化应导致签名变化
        assertNotEquals(sign, SignUtils.sign(body + "x", timestamp, secret), "body 变化签名应变化");
        assertNotEquals(sign, SignUtils.sign(body, timestamp + 1, secret), "timestamp 变化签名应变化");
        assertNotEquals(sign, SignUtils.sign(body, timestamp, secret + "x"), "secret 变化签名应变化");

        // 错误签名应校验失败
        assertFalse(SignUtils.verify(body, timestamp, secret, "wrong-sign"), "错误签名应校验失败");
        assertFalse(SignUtils.verify(body, timestamp, secret, null), "null 签名应校验失败");
        assertFalse(SignUtils.verify(body, timestamp, secret, ""), "空签名应校验失败");
    }
}
