package com.lightmall.order.service.impl;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.lightmall.common.exception.BizException;
import com.lightmall.common.result.ResultCode;
import com.lightmall.order.constant.OrderConstants;
import com.lightmall.order.mapper.TOrderLogMapper;
import com.lightmall.order.mapper.TOrderMapper;
import com.lightmall.order.model.entity.TOrder;
import com.lightmall.order.model.entity.TOrderLog;
import com.lightmall.order.service.OrderStateMachine;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * 订单状态机实现
 *
 * <p>基于 {@link OrderConstants#TRANSITIONS} 校验流转合法性,合法则更新订单状态并写日志。
 * 状态更新与日志写入同事务,保证一致。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderStateMachineImpl implements OrderStateMachine {

    private final TOrderMapper orderMapper;
    private final TOrderLogMapper orderLogMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void transition(String orderNo, Integer toStatus, Integer operateType, Long operatorId, String remark) {
        // 1. 查订单
        TOrder order = orderMapper.selectOne(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<TOrder>()
                .eq(TOrder::getOrderNo, orderNo));
        if (order == null) {
            throw new BizException(ResultCode.NOT_FOUND, "订单不存在:" + orderNo);
        }

        Integer fromStatus = order.getStatus();

        // 2. 校验流转合法性
        if (!OrderConstants.canTransition(fromStatus, toStatus)) {
            throw new BizException(ResultCode.ORDER_STATUS_NOT_ALLOW,
                    "订单状态不允许流转:" + OrderConstants.statusText(fromStatus) + " → " + OrderConstants.statusText(toStatus));
        }

        // 3. 更新订单状态
        order.setStatus(toStatus);
        // 状态相关的关键时间戳
        LocalDateTime now = LocalDateTime.now();
        switch (toStatus) {
            case OrderConstants.STATUS_UNSHIPPED -> order.setPayTime(now);
            case OrderConstants.STATUS_UNRECEIVED -> order.setDeliveryTime(now);
            case OrderConstants.STATUS_FINISHED -> order.setReceiveTime(now);
            case OrderConstants.STATUS_CLOSED -> {
                order.setCloseTime(now);
                if (remark != null) {
                    order.setCloseReason(remark);
                }
            }
            default -> { /* 其他状态不额外设置时间戳 */ }
        }
        orderMapper.updateById(order);

        // 4. 写操作日志
        TOrderLog orderLog = new TOrderLog();
        orderLog.setOrderId(order.getId());
        orderLog.setUserId(order.getUserId());
        orderLog.setFromStatus(fromStatus);
        orderLog.setToStatus(toStatus);
        orderLog.setOperateType(operateType);
        orderLog.setOperatorId(operatorId);
        orderLog.setRemark(remark);
        orderLogMapper.insert(orderLog);

        log.info("[状态机] 订单 {} 状态流转 {} → {}, operateType={}, operator={}",
                orderNo, fromStatus, toStatus, operateType, operatorId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void paySuccess(String orderNo, Integer payMethod, String tradeNo) {
        // 1. 流转状态(0→1): 内部校验合法性、设置 payTime、写日志
        transition(orderNo, OrderConstants.STATUS_UNSHIPPED,
                OrderConstants.OPERATE_SYSTEM, null, "支付成功");
        // 2. 补充支付方式与第三方交易号
        orderMapper.update(null, new LambdaUpdateWrapper<TOrder>()
                .eq(TOrder::getOrderNo, orderNo)
                .set(TOrder::getPayType, payMethod)
                .set(TOrder::getPayTradeNo, tradeNo));
        log.info("[状态机] 订单 {} 支付成功, payMethod={}, tradeNo={}", orderNo, payMethod, tradeNo);
    }
}
