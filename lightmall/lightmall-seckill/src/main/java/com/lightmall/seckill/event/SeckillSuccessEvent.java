package com.lightmall.seckill.event;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

/** 秒杀成功事件 - Lua 扣减成功后发布,异步建单 */
@Getter
public class SeckillSuccessEvent extends ApplicationEvent {
    private final Long seckillId;
    private final Long skuId;
    private final Long userId;
    private final Integer quantity;
    private final Integer seckillPrice;
    private final String orderNo;
    private final Long addressId;

    public SeckillSuccessEvent(Object source, Long seckillId, Long skuId, Long userId,
                               Integer quantity, Integer seckillPrice, String orderNo, Long addressId) {
        super(source);
        this.seckillId = seckillId;
        this.skuId = skuId;
        this.userId = userId;
        this.quantity = quantity;
        this.seckillPrice = seckillPrice;
        this.orderNo = orderNo;
        this.addressId = addressId;
    }
}
