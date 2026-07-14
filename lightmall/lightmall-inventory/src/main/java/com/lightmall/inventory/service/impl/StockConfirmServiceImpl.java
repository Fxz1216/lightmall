package com.lightmall.inventory.service.impl;

import com.lightmall.common.exception.BizException;
import com.lightmall.common.redis.RedisConstants;
import com.lightmall.common.redis.RedisService;
import com.lightmall.inventory.mapper.SkuMapper;
import com.lightmall.inventory.model.dto.StockConfirmDTO;
import com.lightmall.inventory.model.entity.Sku;
import com.lightmall.inventory.service.StockConfirmService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 库存确认扣减服务实现
 *
 * <p>三阶段一致性中的"确认"阶段:支付成功后调用,将预扣库存正式落库。
 * 流程: 读取预扣记录 → DB 原子扣减 → 删除预扣记录 → 更新 Redis 缓存。</p>
 *
 * <p>DB 扣减使用 {@code stock >= quantity} 条件兜底,保证不超卖;
 * Redis 库存已在预扣阶段扣减,此处仅同步缓存与 DB 一致。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StockConfirmServiceImpl implements StockConfirmService {

    /** 预扣记录 key 前缀 lm:inventory:reserved:{orderNo} */
    private static final String RESERVED_STOCK = "lm:inventory:reserved:";

    private final RedisService redisService;
    private final SkuMapper skuMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean confirm(StockConfirmDTO dto) {
        Long skuId = dto.getSkuId();
        String orderNo = dto.getOrderNo();

        // 1. 读取预扣记录,获取实际预扣数量(权威来源)
        String reservedKey = RESERVED_STOCK + orderNo;
        String reserved = redisService.get(reservedKey);
        int quantity;
        if (reserved != null) {
            // 预扣记录值格式: skuId:quantity
            String[] parts = reserved.split(":");
            quantity = Integer.parseInt(parts[1]);
            Long reservedSkuId = Long.parseLong(parts[0]);
            if (!reservedSkuId.equals(skuId)) {
                log.warn("[STOCK-CONFIRM] skuId 不一致 入参={} 预扣记录={} orderNo={},以预扣记录为准",
                        skuId, reservedSkuId, orderNo);
                skuId = reservedSkuId;
            }
        } else {
            // 预扣记录已失效,回退使用入参 quantity
            quantity = dto.getQuantity();
            log.warn("[STOCK-CONFIRM] 预扣记录不存在 orderNo={},回退使用入参 quantity={}", orderNo, quantity);
        }

        // 2. DB 原子扣减(WHERE stock >= quantity 兜底,防超卖)
        int rows = skuMapper.deductStock(skuId, quantity);
        if (rows == 0) {
            log.error("[STOCK-CONFIRM] DB 库存不足 skuId={} qty={} orderNo={}", skuId, quantity, orderNo);
            throw new BizException(1001, "DB 库存不足,确认扣减失败");
        }
        log.info("[STOCK-CONFIRM] DB 扣减成功 skuId={} qty={} orderNo={}", skuId, quantity, orderNo);

        // 3. 删除预扣记录(已落库,预扣记录使命完成)
        redisService.delete(reservedKey);

        // 4. 更新 Redis 缓存:同步为 DB 最新库存,保证缓存与 DB 一致
        Sku sku = skuMapper.selectById(skuId);
        if (sku != null) {
            String stockKey = RedisConstants.PRODUCT_STOCK + skuId;
            redisService.set(stockKey, String.valueOf(sku.getStock()));
            log.debug("[STOCK-CONFIRM] Redis 缓存已同步 skuId={} stock={}", skuId, sku.getStock());
        }

        return true;
    }
}
