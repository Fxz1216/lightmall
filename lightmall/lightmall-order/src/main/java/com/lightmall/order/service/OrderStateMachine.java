package com.lightmall.order.service;

/**
 * 订单状态机
 *
 * <p>负责订单状态流转的合法校验与日志记录,所有状态变更必须经由此处,
 * 保证流转可追溯、规则统一。</p>
 */
public interface OrderStateMachine {

    /**
     * 执行状态流转
     *
     * @param orderNo     订单号
     * @param toStatus    目标状态
     * @param operateType 操作类型:1-用户,2-商家,3-系统
     * @param operatorId  操作人 ID(系统操作可为 null)
     * @param remark      备注
     */
    void transition(String orderNo, Integer toStatus, Integer operateType, Long operatorId, String remark);

    /**
     * 支付成功回调: 待支付 → 待发货,并记录支付方式与第三方交易号
     *
     * @param orderNo   订单号
     * @param payMethod 支付方式:1-微信,2-支付宝
     * @param tradeNo   第三方交易号
     */
    void paySuccess(String orderNo, Integer payMethod, String tradeNo);
}
