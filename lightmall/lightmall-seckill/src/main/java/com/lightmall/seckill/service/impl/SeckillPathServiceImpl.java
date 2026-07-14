package com.lightmall.seckill.service.impl;

import cn.hutool.crypto.SecureUtil;
import com.lightmall.common.exception.BizException;
import com.lightmall.common.redis.RedisConstants;
import com.lightmall.common.redis.RedisService;
import com.lightmall.seckill.model.vo.SeckillPathVO;
import com.lightmall.seckill.service.SeckillPathService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

/** 秒杀动态路径服务 - 生成 60s 一次性 pathKey */
@Slf4j
@Service
@RequiredArgsConstructor
public class SeckillPathServiceImpl implements SeckillPathService {

    private final RedisService redisService;

    @Value("${lightmall.seckill.path-ttl:60}")
    private Long pathTtl;

    @Override
    public SeckillPathVO generatePath(Long seckillId, Long userId) {
        // md5(seckillId + userId + UUID + nanoTime)
        String raw = String.valueOf(seckillId) + userId + UUID.randomUUID() + System.nanoTime();
        String pathKey = SecureUtil.md5(raw);
        String redisKey = RedisConstants.SECKILL_PATH + seckillId + ":" + userId;
        redisService.set(redisKey, pathKey, pathTtl, TimeUnit.SECONDS);
        log.info("[SECKILL-PATH] 生成 pathKey seckillId={} userId={}", seckillId, userId);
        return SeckillPathVO.builder()
                .path("/seckill/execute?key=" + pathKey)
                .pathKey(pathKey)
                .expireIn(pathTtl.intValue())
                .build();
    }

    @Override
    public void verify(Long seckillId, String pathKey, Long userId) {
        String redisKey = RedisConstants.SECKILL_PATH + seckillId + ":" + userId;
        String saved = redisService.get(redisKey);
        if (saved == null || !saved.equals(pathKey)) {
            throw new BizException(1003, "秒杀链接无效或已过期");
        }
        // 一次性消费
        redisService.delete(redisKey);
    }
}
