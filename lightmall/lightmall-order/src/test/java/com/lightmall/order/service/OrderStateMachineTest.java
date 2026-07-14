package com.lightmall.order.service;

import com.lightmall.common.exception.BizException;
import com.lightmall.order.constant.OrderConstants;
import com.lightmall.order.mapper.TOrderLogMapper;
import com.lightmall.order.mapper.TOrderMapper;
import com.lightmall.order.model.entity.TOrder;
import com.lightmall.order.service.impl.OrderStateMachineImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 订单状态机单元测试
 *
 * <p>验证合法流转成功更新状态并写日志,非法流转抛业务异常且不修改订单。</p>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class OrderStateMachineTest {

    @InjectMocks
    private OrderStateMachineImpl stateMachine;

    @Mock private TOrderMapper orderMapper;
    @Mock private TOrderLogMapper orderLogMapper;

    /**
     * 合法流转:0 待支付 → 4 已关闭(用户取消)
     */
    @Test
    void testLegalTransition() {
        TOrder order = new TOrder();
        order.setId(1L);
        order.setOrderNo("ON001");
        order.setUserId(1001L);
        order.setStatus(OrderConstants.STATUS_UNPAID);
        when(orderMapper.selectOne(any())).thenReturn(order);

        stateMachine.transition("ON001", OrderConstants.STATUS_CLOSED,
                OrderConstants.OPERATE_USER, 1001L, "用户取消");

        // 验证订单状态更新为 4,且设置 closeTime
        ArgumentCaptor<TOrder> captor = ArgumentCaptor.forClass(TOrder.class);
        verify(orderMapper).updateById(captor.capture());
        assertEquals(OrderConstants.STATUS_CLOSED, captor.getValue().getStatus());
        assertNotNull(captor.getValue().getCloseTime());
        // 验证写日志
        verify(orderLogMapper).insert(any());
    }

    /**
     * 非法流转:0 待支付 → 3 已完成(应抛异常)
     */
    @Test
    void testIllegalTransitionThrows() {
        TOrder order = new TOrder();
        order.setId(1L);
        order.setOrderNo("ON001");
        order.setUserId(1001L);
        order.setStatus(OrderConstants.STATUS_UNPAID);
        when(orderMapper.selectOne(any())).thenReturn(order);

        assertThrows(BizException.class, () ->
                stateMachine.transition("ON001", OrderConstants.STATUS_FINISHED,
                        OrderConstants.OPERATE_USER, 1001L, "非法流转"));

        // 验证未更新订单、未写日志
        verify(orderMapper, never()).updateById(any());
        verify(orderLogMapper, never()).insert(any());
    }

    /**
     * 合法流转:2 待收货 → 3 已完成(确认收货)
     */
    @Test
    void testConfirmReceiveTransition() {
        TOrder order = new TOrder();
        order.setId(1L);
        order.setOrderNo("ON002");
        order.setUserId(1001L);
        order.setStatus(OrderConstants.STATUS_UNRECEIVED);
        when(orderMapper.selectOne(any())).thenReturn(order);

        stateMachine.transition("ON002", OrderConstants.STATUS_FINISHED,
                OrderConstants.OPERATE_USER, 1001L, "用户确认收货");

        ArgumentCaptor<TOrder> captor = ArgumentCaptor.forClass(TOrder.class);
        verify(orderMapper).updateById(captor.capture());
        assertEquals(OrderConstants.STATUS_FINISHED, captor.getValue().getStatus());
        assertNotNull(captor.getValue().getReceiveTime());
    }
}
