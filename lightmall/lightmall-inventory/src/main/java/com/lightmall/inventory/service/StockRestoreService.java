package com.lightmall.inventory.service;

import com.lightmall.inventory.model.dto.StockRestoreDTO;

/**
 * 库存回滚服务
 *
 * <p>订单超时未支付/取消时调用,回滚 Redis 预扣库存并加回 DB。</p>
 */
public interface StockRestoreService {

    /**
     * 回滚预扣库存
     *
     * @param dto 回滚参数(skuId / quantity / orderNo)
     * @return true-回滚成功
     */
    boolean restore(StockRestoreDTO dto);
}
