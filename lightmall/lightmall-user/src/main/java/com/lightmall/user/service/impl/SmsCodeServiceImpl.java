package com.lightmall.user.service.impl;

import com.lightmall.common.exception.BizException;
import com.lightmall.common.redis.RedisConstants;
import com.lightmall.common.redis.RedisService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

/**
 * 短信验证码服务实现
 *
 * <p>Redis Key 设计(对齐表结构设计文档 9.2):</p>
 * <ul>
 *   <li>验证码: lm:user:sms:{phone}:{scene}  TTL 300s</li>
 *   <li>发送频控: lm:user:sms:lock:{phone}  TTL 60s</li>
 * </ul>
 *
 * <p>开发环境固定验证码 123456,生产环境对接阿里云短信。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SmsCodeServiceImpl implements com.lightmall.user.service.SmsCodeService {

    private final RedisService redisService;

    @Value("${lightmall.user.sms-code.dev-fixed:123456}")
    private String devFixedCode;

    @Value("${lightmall.user.sms-code.ttl:300}")
    private Long ttl;

    @Value("${lightmall.user.sms-code.send-interval:60}")
    private Long sendInterval;

    @Override
    public void send(String phone, String scene) {
        // 1. 频控: 60 秒内不可重复发送
        String lockKey = RedisConstants.PREFIX + "user:sms:lock:" + phone;
        if (Boolean.TRUE.equals(redisService.hasKey(lockKey))) {
            throw new BizException(1001, "发送过于频繁,请60秒后重试");
        }

        // 2. 生成验证码 (开发环境固定 123456, 生产环境随机 6 位)
        String code = devFixedCode;
        // 生产环境应: String.valueOf((int)((Math.random() * 9 + 1) * 100000));
        log.info("[SMS] 发送验证码 phone={} scene={} code={} (开发环境固定码)", phone, scene, code);

        // 3. 存入 Redis: lm:user:sms:{phone}:{scene}
        String codeKey = RedisConstants.USER_SMS_CODE + phone + ":" + scene;
        redisService.set(codeKey, code, ttl, TimeUnit.SECONDS);

        // 4. 设置频控锁
        redisService.set(lockKey, "1", sendInterval, TimeUnit.SECONDS);
    }

    @Override
    public boolean verify(String phone, String scene, String smsCode) {
        String codeKey = RedisConstants.USER_SMS_CODE + phone + ":" + scene;
        String saved = redisService.get(codeKey);
        if (saved == null) {
            throw new BizException(1002, "验证码已过期,请重新获取");
        }
        if (!saved.equals(smsCode)) {
            throw new BizException(1002, "验证码错误");
        }
        // 校验成功后删除,保证一次性使用
        redisService.delete(codeKey);
        return true;
    }
}
