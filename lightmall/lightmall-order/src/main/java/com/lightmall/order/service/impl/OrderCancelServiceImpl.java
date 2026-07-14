package com.lightmall.order.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lightmall.common.exception.BizException;
import com.lightmall.common.result.Result;
import com.lightmall.common.result.ResultCode;
import com.lightmall.order.constant.OrderConstants;
import com.lightmall.order.feign.CouponFeignClient;
import com.lightmall.order.feign.InventoryFeignClient;
import com.lightmall.order.feign.dto.CouponLockDTO;
import com.lightmall.order.feign.dto.StockRestoreDTO;
import com.lightmall.order.mapper.TOrderItemMapper;
import com.lightmall.order.mapper.TOrderMapper;
import com.lightmall.order.model.entity.TOrder;
import com.lightmall.order.model.entity.TOrderItem;
import com.lightmall.order.service.OrderCancelService;
import com.lightmall.order.service.OrderStateMachine;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 订单取消服务实现
 *
 * <p>流程:校验状态(仅待支付可取消)→ 状态机流转到"已关闭" → 恢复库存(Feign /restore)
 * → 释放优惠券(Feign /unlock)。</p>
 *
 * <p>库存与券的释放为补偿操作,容忍部分失败(记日志,后续对账),不阻塞状态流转。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderCancelServiceImpl implements OrderCancelService {

    private final TOrderMapper orderMapper;
    private final TOrderItemMapper orderItemMapper;
    private final OrderStateMachine orderStateMachine;
    private final InventoryFeignClient inventoryFeignClient;
    private final CouponFeignClient couponFeignClient;

    @Override
    public void cancel(Long userId, String orderNo, String reason) {
        TOrder order = requireOrder(orderNo);
        if (!userId.equals(order.getUserId())) {
            throw new BizException(ResultCode.NOT_FOUND, "订单不存在");
        }
        if (order.getStatus() != OrderConstants.STATUS_UNPAID) {
            throw new BizException(ResultCode.ORDER_STATUS_NOT_ALLOW, "仅待支付订单可取消");
        }
        doCancel(order, reason, OrderConstants.OPERATE_USER, userId);
    }

    @Override
    public void systemCancel(String orderNo, String reason) {
        TOrder order = requireOrder(orderNo);
        if (order.getStatus() != OrderConstants.STATUS_UNPAID) {
            // 已被支付或取消,跳过
            log.info("[超时关单] 订单 {} 当前状态 {} 非待支付,跳过", orderNo, order.getStatus());
            return;
        }
        doCancel(order, reason, OrderConstants.OPERATE_SYSTEM, null);
    }

    /**
     * 取消/关单公共逻辑
     */
    private void doCancel(TOrder order, String reason, int operateType, Long operatorId) {
        String orderNo = order.getOrderNo();

        // 1. 状态机流转到"已关闭"(更新状态、closeTime、closeReason 并写日志)
        orderStateMachine.transition(orderNo, OrderConstants.STATUS_CLOSED, operateType, operatorId, reason);

        // 2. 恢复库存:查订单明细,逐个 Feign /restore
        List<TOrderItem> items = orderItemMapper.selectList(new LambdaQueryWrapper<TOrderItem>()
                .eq(TOrderItem::getOrderId, order.getId()));
        for (TOrderItem item : items) {
            StockRestoreDTO restore = new StockRestoreDTO();
            restore.setSkuId(item.getSkuId());
            restore.setQuantity(item.getQuantity());
            restore.setOrderNo(orderNo);
            try {
                Result<Boolean> r = inventoryFeignClient.restore(restore);
                if (r == null || !r.isSuccess() || !Boolean.TRUE.equals(r.getData())) {
                    log.error("[订单取消] 库存恢复失败 orderNo={} skuId={},需人工对账", orderNo, item.getSkuId());
                }
            } catch (Exception e) {
                log.error("[订单取消] 库存恢复异常 orderNo={} skuId={}: {}", orderNo, item.getSkuId(), e.getMessage());
            }
        }

        // 3. 释放优惠券:若订单使用了优惠券(discountAmount > 0),Feign /unlock(仅凭 orderNo)
        if (order.getDiscountAmount() != null && order.getDiscountAmount() > 0) {
            CouponLockDTO unlockDTO = new CouponLockDTO();
            unlockDTO.setOrderNo(orderNo);
            try {
                Result<Boolean> r = couponFeignClient.unlockCoupon(unlockDTO);
                if (r == null || !r.isSuccess() || !Boolean.TRUE.equals(r.getData())) {
                    log.error("[订单取消] 优惠券释放失败 orderNo={},需人工对账", orderNo);
                }
            } catch (Exception e) {
                log.error("[订单取消] 优惠券释放异常 orderNo={}: {}", orderNo, e.getMessage());
            }
        }

        log.info("[订单取消] 完成 orderNo={} operateType={} reason={}", orderNo, operateType, reason);
    }

    private TOrder requireOrder(String orderNo) {
        TOrder order = orderMapper.selectOne(new LambdaQueryWrapper<TOrder>()
                .eq(TOrder::getOrderNo, orderNo));
        if (order == null) {
            throw new BizException(ResultCode.NOT_FOUND, "订单不存在:" + orderNo);
        }
        return order;
    }
}
