package com.lightmall.order.service;

/**
 * 订单取消服务
 *
 * <p>负责订单取消/超时关单的状态流转与资源释放(库存回滚、优惠券释放)。</p>
 */
public interface OrderCancelService {

    /**
     * 用户主动取消订单(仅待支付状态可取消)
     *
     * @param userId  用户 ID
     * @param orderNo 订单号
     * @param reason  取消原因
     */
    void cancel(Long userId, String orderNo, String reason);

    /**
     * 系统超时自动关单(待支付且超过 close-timeout)
     *
     * @param orderNo 订单号
     * @param reason  关单原因
     */
    void systemCancel(String orderNo, String reason);
}
