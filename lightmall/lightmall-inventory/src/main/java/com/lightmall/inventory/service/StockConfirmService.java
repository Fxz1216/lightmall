package com.lightmall.inventory.service;

import com.lightmall.inventory.model.dto.StockConfirmDTO;

/**
 * 库存确认扣减服务
 *
 * <p>支付成功后调用,将预扣库存正式落库(DB 扣减)并清理预扣记录。</p>
 */
public interface StockConfirmService {

    /**
     * 确认扣减(支付成功后 DB 落库)
     *
     * @param dto 确认参数(skuId / quantity / orderNo)
     * @return true-确认成功
     * @throws com.lightmall.common.exception.BizException DB 库存不足
     */
    boolean confirm(StockConfirmDTO dto);
}
