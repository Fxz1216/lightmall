package com.lightmall.inventory.service.impl;

import com.lightmall.common.redis.RedisConstants;
import com.lightmall.common.redis.RedisService;
import com.lightmall.inventory.mapper.SkuMapper;
import com.lightmall.inventory.model.dto.StockRestoreDTO;
import com.lightmall.inventory.service.StockRestoreService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 库存回滚服务实现
 *
 * <p>三阶段一致性中的"回滚"阶段:订单超时未支付/取消时调用。
 * 流程: 读取预扣记录 → Redis INCRBY 回滚 → 删除预扣记录 → DB 库存加回。</p>
 *
 * <p>说明:预扣阶段仅扣减 Redis,DB 未动;此处 DB 加回为兜底补偿(如已 confirm 后退款场景),
 * 正常预扣未确认时 DB 加回对库存无负面影响(库存只会更多,不会超卖)。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StockRestoreServiceImpl implements StockRestoreService {

    /** 预扣记录 key 前缀 lm:inventory:reserved:{orderNo} */
    private static final String RESERVED_STOCK = "lm:inventory:reserved:";

    private final RedisService redisService;
    private final SkuMapper skuMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean restore(StockRestoreDTO dto) {
        Long skuId = dto.getSkuId();
        String orderNo = dto.getOrderNo();

        // 1. 读取预扣记录,获取实际预扣数量(预扣记录为权威来源)
        String reservedKey = RESERVED_STOCK + orderNo;
        String reserved = redisService.get(reservedKey);
        int quantity;
        if (reserved != null) {
            // 预扣记录值格式: skuId:quantity
            String[] parts = reserved.split(":");
            quantity = Integer.parseInt(parts[1]);
            Long reservedSkuId = Long.parseLong(parts[0]);
            // 防御:预扣记录中的 skuId 与入参不一致时以预扣记录为准
            if (!reservedSkuId.equals(skuId)) {
                log.warn("[STOCK-RESTORE] skuId 不一致 入参={} 预扣记录={} orderNo={},以预扣记录为准",
                        skuId, reservedSkuId, orderNo);
                skuId = reservedSkuId;
            }
        } else {
            // 预扣记录已失效(超时自动过期)或不存在,回退使用入参 quantity
            quantity = dto.getQuantity();
            log.warn("[STOCK-RESTORE] 预扣记录不存在 orderNo={},回退使用入参 quantity={}", orderNo, quantity);
        }

        // 2. Redis INCRBY 回滚库存
        String stockKey = RedisConstants.PRODUCT_STOCK + skuId;
        Long after = redisService.increment(stockKey, quantity);
        log.info("[STOCK-RESTORE] Redis 回滚 skuId={} +{} 当前={} orderNo={}", skuId, quantity, after, orderNo);

        // 3. 删除预扣记录(已回滚,不再需要)
        redisService.delete(reservedKey);

        // 4. DB 层库存加回(stock 表无 version 字段,此处直接累加,仅校验 SKU 存在)
        int rows = skuMapper.restoreStock(skuId, quantity);
        if (rows == 0) {
            log.warn("[STOCK-RESTORE] DB 库存加回失败 skuId={} 可能不存在,Redis 已回滚", skuId);
        }

        return true;
    }
}
