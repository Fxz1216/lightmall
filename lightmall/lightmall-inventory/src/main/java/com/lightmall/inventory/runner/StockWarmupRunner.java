package com.lightmall.inventory.runner;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lightmall.common.redis.RedisConstants;
import com.lightmall.common.redis.RedisService;
import com.lightmall.inventory.mapper.SkuMapper;
import com.lightmall.inventory.model.entity.Sku;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 库存预热器
 *
 * <p>服务启动时将所有上架(status=1)SKU 的 stock 同步到 Redis {@code lm:product:stock:{skuId}}。</p>
 *
 * <p>使用 SETNX(不存在才设置)防止覆盖已在运行中扣减的库存值:
 * 若 key 已存在(说明 Redis 中已有实时库存),则跳过,避免用 DB 旧值覆盖 Redis 实时值。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StockWarmupRunner implements ApplicationRunner {

    private final SkuMapper skuMapper;
    private final RedisService redisService;

    @Override
    public void run(ApplicationArguments args) {
        // 查询所有上架 SKU
        List<Sku> skuList = skuMapper.selectList(
                new LambdaQueryWrapper<Sku>().eq(Sku::getStatus, 1));

        int warmupCount = 0;
        int skipCount = 0;
        for (Sku sku : skuList) {
            String stockKey = RedisConstants.PRODUCT_STOCK + sku.getId();
            // SETNX: 仅当 key 不存在时设置,避免覆盖已扣减的实时库存
            // 注意: timeout必须>0,Redis不接受PX 0。用24小时兜底(TTL会在seckill结束或定时清理)
            Boolean ok = redisService.setIfAbsent(
                    stockKey, String.valueOf(sku.getStock()), 86400, java.util.concurrent.TimeUnit.SECONDS);
            if (Boolean.TRUE.equals(ok)) {
                warmupCount++;
            } else {
                skipCount++;
            }
        }

        log.info("[STOCK-WARMUP] 库存预热完成 总数={} 预热={} 跳过(已存在)={}",
                skuList.size(), warmupCount, skipCount);
    }
}
