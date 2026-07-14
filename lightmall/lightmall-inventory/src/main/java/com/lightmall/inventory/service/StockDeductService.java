package com.lightmall.inventory.service;

import com.lightmall.inventory.model.dto.StockDeductDTO;

/**
 * 库存预扣服务
 *
 * <p>下单/秒杀时调用,通过 Redis Lua 脚本原子预扣库存,保证高并发下不超卖。</p>
 */
public interface StockDeductService {

    /**
     * 预扣库存(Redis 原子操作)
     *
     * @param dto 预扣参数(skuId / quantity / orderNo)
     * @return true-预扣成功
     * @throws com.lightmall.common.exception.BizException 库存不足(1001)或库存未预热
     */
    boolean deduct(StockDeductDTO dto);
}
