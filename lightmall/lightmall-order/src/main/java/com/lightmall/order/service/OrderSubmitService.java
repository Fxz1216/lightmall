package com.lightmall.order.service;

import com.lightmall.order.model.dto.OrderSubmitDTO;
import com.lightmall.order.model.vo.OrderSubmitVO;

import java.util.Map;

/**
 * 订单提交服务(核心下单链路)
 *
 * <p>负责下单全流程:幂等校验 → 参数校验 → 金额计算 → 库存预扣 → 事务落库 →
 * 锁定优惠券 → 清购物车 → 写日志 → 异步后置处理。</p>
 */
public interface OrderSubmitService {

    /**
     * 提交订单
     *
     * @param userId 用户 ID
     * @param dto    下单参数
     * @return 订单号、实付金额、支付截止时间
     */
    OrderSubmitVO submit(Long userId, OrderSubmitDTO dto);

    /**
     * 秒杀专用建单(由 seckill-service 通过 Feign 调用)
     *
     * <p>秒杀库存已在 Redis Lua 扣减,此处只负责落库:创建 TOrder + TOrderItem + TOrderLog。
     * 不再扣库存、不走购物车、不锁优惠券。</p>
     *
     * @param params 含 orderNo/seckillId/skuId/userId/quantity/seckillPrice
     */
    void submitSeckill(Map<String, Object> params);
}
