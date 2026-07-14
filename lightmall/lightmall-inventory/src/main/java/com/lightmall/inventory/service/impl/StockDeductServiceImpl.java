package com.lightmall.inventory.service.impl;

import com.lightmall.common.exception.BizException;
import com.lightmall.common.redis.RedisConstants;
import com.lightmall.inventory.model.dto.StockDeductDTO;
import com.lightmall.inventory.service.StockDeductService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 库存预扣服务实现(核心:Redis Lua 原子预扣)
 *
 * <p>三阶段一致性中的"预扣"阶段:仅操作 Redis,不动 DB。
 * 预扣成功后写入预扣记录 {@code lm:inventory:reserved:{orderNo} = skuId:quantity}(30 分钟 TTL),
 * 供后续 confirm(确认) / restore(回滚) 使用。</p>
 *
 * <p>Lua 脚本返回值:
 * <ul>
 *   <li>{@code 1}  - 预扣成功</li>
 *   <li>{@code -1} - 库存不足 → 抛 {@code BizException(1001)}</li>
 *   <li>{@code -2} - 库存未预热 → 抛 {@code BizException}</li>
 * </ul>
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StockDeductServiceImpl implements StockDeductService {

    /** 预扣记录 key 前缀 lm:inventory:reserved:{orderNo} */
    private static final String RESERVED_STOCK = "lm:inventory:reserved:";

    private final StringRedisTemplate stringRedisTemplate;
    private final DefaultRedisScript<Long> stockDeductScript;

    @Override
    public boolean deduct(StockDeductDTO dto) {
        Long skuId = dto.getSkuId();
        Integer quantity = dto.getQuantity();
        String orderNo = dto.getOrderNo();

        String stockKey = RedisConstants.PRODUCT_STOCK + skuId;
        String reservedKey = RESERVED_STOCK + orderNo;
        // 预扣记录值: skuId:quantity,供 restore/confirm 解析
        String reservedValue = skuId + ":" + quantity;

        Long ret = stringRedisTemplate.execute(
                stockDeductScript,
                List.of(stockKey, reservedKey),
                String.valueOf(quantity), reservedValue);

        if (ret == null) {
            throw new BizException(500, "库存预扣脚本执行异常,orderNo=" + orderNo);
        }

        switch (ret.intValue()) {
            case 1:
                log.info("[STOCK-DEDUCT] 预扣成功 skuId={} qty={} orderNo={}", skuId, quantity, orderNo);
                return true;
            case -1:
                log.warn("[STOCK-DEDUCT] 库存不足 skuId={} qty={} orderNo={}", skuId, quantity, orderNo);
                throw new BizException(1001, "库存不足");
            case -2:
                log.warn("[STOCK-DEDUCT] 库存未预热 skuId={} orderNo={}", skuId, orderNo);
                throw new BizException(1001, "库存未预热,请稍后重试: " + skuId);
            default:
                throw new BizException(500, "库存预扣未知返回值: " + ret);
        }
    }
}
