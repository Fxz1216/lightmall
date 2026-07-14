package com.lightmall.seckill.runner;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lightmall.common.redis.RedisConstants;
import com.lightmall.common.redis.RedisService;
import com.lightmall.seckill.mapper.SeckillProductMapper;
import com.lightmall.seckill.model.entity.SeckillProduct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.TimeUnit;

/** 秒杀库存预热 - 启动时 + 每5分钟扫描即将开始的场次 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SeckillActivityInitializer implements ApplicationRunner {

    private final SeckillProductMapper productMapper;
    private final RedisService redisService;

    @Override
    public void run(ApplicationArguments args) {
        warmUp();
    }

    @Scheduled(cron = "0 */5 * * * ?")
    public void scanAndWarmUp() {
        warmUp();
    }

    private void warmUp() {
        List<SeckillProduct> list = productMapper.selectList(
                new LambdaQueryWrapper<SeckillProduct>().eq(SeckillProduct::getStatus, 1));
        for (SeckillProduct p : list) {
            String key = RedisConstants.SECKILL_STOCK + p.getId() + ":" + p.getSkuId();
            // SET 每次重启覆盖, 方便演示重置库存
            redisService.set(key, String.valueOf(p.getSeckillStock()), 86400, TimeUnit.SECONDS);
        }
        log.info("[SECKILL] 库存预热完成,共 {} 个 SKU", list.size());
    }
}
