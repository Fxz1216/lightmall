package com.lightmall.order.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lightmall.common.context.UserContext;
import com.lightmall.common.exception.BizException;
import com.lightmall.common.result.PageResult;
import com.lightmall.common.result.ResultCode;
import com.lightmall.order.constant.OrderConstants;
import com.lightmall.order.mapper.TOrderItemMapper;
import com.lightmall.order.mapper.TOrderLogMapper;
import com.lightmall.order.mapper.TOrderMapper;
import com.lightmall.order.model.dto.OrderQueryDTO;
import com.lightmall.order.model.entity.TOrder;
import com.lightmall.order.model.entity.TOrderLog;
import com.lightmall.order.model.vo.OrderListVO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link OrderQueryServiceImpl} 单元测试
 *
 * <p>纯 Mockito 单元测试,不启动 Spring 容器,避免依赖 Nacos/MySQL/Redis。</p>
 */
@ExtendWith(MockitoExtension.class)
class OrderQueryServiceImplTest {

    @Mock
    private TOrderMapper orderMapper;

    @Mock
    private TOrderItemMapper orderItemMapper;

    @Mock
    private TOrderLogMapper orderLogMapper;

    @InjectMocks
    private OrderQueryServiceImpl orderQueryService;

    @AfterEach
    void tearDown() {
        // 清理 ThreadLocal,避免用例间串扰
        UserContext.clear();
    }

    // ============ adminList ============

    @Test
    @DisplayName("adminList:有 status 过滤,返回匹配订单且 statusText 正确")
    void adminList_有status过滤_返回匹配订单() {
        // given:两条待发货订单
        TOrder o1 = buildOrder("NO001", OrderConstants.STATUS_UNSHIPPED, 1000, 1000);
        TOrder o2 = buildOrder("NO002", OrderConstants.STATUS_UNSHIPPED, 2000, 2000);
        Page<TOrder> page = buildPage(List.of(o1, o2), 2L);

        when(orderMapper.selectPage(any(Page.class), any(LambdaQueryWrapper.class))).thenReturn(page);
        // queryList 中对每条订单查简略明细
        when(orderItemMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(Collections.emptyList());

        OrderQueryDTO dto = new OrderQueryDTO();
        dto.setStatus(OrderConstants.STATUS_UNSHIPPED);

        // when
        PageResult<OrderListVO> result = orderQueryService.adminList(dto);

        // then
        assertEquals(2, result.getRecords().size());
        assertEquals(2L, result.getTotal());
        OrderListVO vo1 = result.getRecords().get(0);
        assertEquals("NO001", vo1.getOrderNo());
        assertEquals(OrderConstants.STATUS_UNSHIPPED, vo1.getStatus());
        assertEquals("待发货", vo1.getStatusText());
        OrderListVO vo2 = result.getRecords().get(1);
        assertEquals("待发货", vo2.getStatusText());
        // 每条订单都查了一次明细
        verify(orderItemMapper, times(2)).selectList(any(LambdaQueryWrapper.class));
    }

    @Test
    @DisplayName("adminList:无过滤条件,返回全部订单(简化为验证调用次数与返回)")
    void adminList_无过滤_返回全部订单() {
        // given:无 status / 日期过滤 → 返回 3 条全量订单
        TOrder o1 = buildOrder("A1", OrderConstants.STATUS_UNPAID, 100, 100);
        TOrder o2 = buildOrder("A2", OrderConstants.STATUS_UNSHIPPED, 200, 200);
        TOrder o3 = buildOrder("A3", OrderConstants.STATUS_FINISHED, 300, 300);
        Page<TOrder> page = buildPage(List.of(o1, o2, o3), 3L);

        when(orderMapper.selectPage(any(Page.class), any(LambdaQueryWrapper.class))).thenReturn(page);
        when(orderItemMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(Collections.emptyList());

        OrderQueryDTO dto = new OrderQueryDTO();
        // 不设置 status / startDate / endDate

        // when
        PageResult<OrderListVO> result = orderQueryService.adminList(dto);

        // then:selectPage 仅调用一次,且返回全量订单
        verify(orderMapper, times(1)).selectPage(any(Page.class), any(LambdaQueryWrapper.class));
        assertEquals(3, result.getRecords().size());
        assertEquals(3L, result.getTotal());
    }

    // ============ deliver ============

    @Test
    @DisplayName("deliver:状态为待发货,成功流转到待收货并写入物流与日志")
    void deliver_状态为待发货_成功流转() {
        // given
        Long operatorId = 99L;
        UserContext.setUserId(operatorId);

        TOrder order = buildOrder("NO100", OrderConstants.STATUS_UNSHIPPED, 5000, 5000);
        order.setId(1001L);
        order.setUserId(2002L);
        when(orderMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(order);

        // when
        orderQueryService.deliver("NO100", "SF", "SF1234567890");

        // then:验证 updateById 接收的订单字段
        ArgumentCaptor<TOrder> orderCaptor = ArgumentCaptor.forClass(TOrder.class);
        verify(orderMapper).updateById(orderCaptor.capture());
        TOrder updated = orderCaptor.getValue();
        assertEquals(OrderConstants.STATUS_UNRECEIVED, updated.getStatus());
        assertEquals("SF", updated.getDeliveryCompany());
        assertEquals("SF1234567890", updated.getDeliveryNo());
        assertNotNull(updated.getDeliveryTime());

        // 验证日志写入
        ArgumentCaptor<TOrderLog> logCaptor = ArgumentCaptor.forClass(TOrderLog.class);
        verify(orderLogMapper).insert(logCaptor.capture());
        TOrderLog log = logCaptor.getValue();
        assertEquals(1001L, log.getOrderId());
        assertEquals(2002L, log.getUserId());
        assertEquals(OrderConstants.STATUS_UNSHIPPED, log.getFromStatus());
        assertEquals(OrderConstants.STATUS_UNRECEIVED, log.getToStatus());
        assertEquals(OrderConstants.OPERATE_MERCHANT, log.getOperateType());
        assertEquals(operatorId, log.getOperatorId());
        assertEquals("商家发货", log.getRemark());
    }

    @Test
    @DisplayName("deliver:状态非待发货,抛出 ORDER_STATUS_NOT_ALLOW")
    void deliver_状态非待发货_抛异常() {
        // given:订单已是待收货(2)
        TOrder order = buildOrder("NO200", OrderConstants.STATUS_UNRECEIVED, 1000, 1000);
        when(orderMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(order);

        // when & then
        BizException ex = assertThrows(BizException.class,
                () -> orderQueryService.deliver("NO200", "YT", "YT999"));
        assertEquals(ResultCode.ORDER_STATUS_NOT_ALLOW.getCode(), ex.getCode());
        // 状态不允许时不应写库
        verify(orderMapper, never()).updateById(any(TOrder.class));
        verify(orderLogMapper, never()).insert(any(TOrderLog.class));
    }

    @Test
    @DisplayName("deliver:订单不存在,抛出 NOT_FOUND")
    void deliver_订单不存在_抛异常() {
        // given
        when(orderMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null);

        // when & then
        BizException ex = assertThrows(BizException.class,
                () -> orderQueryService.deliver("NOT_EXIST", "SF", "SF000"));
        assertEquals(ResultCode.NOT_FOUND.getCode(), ex.getCode());
        verify(orderMapper, never()).updateById(any(TOrder.class));
        verify(orderLogMapper, never()).insert(any(TOrderLog.class));
    }

    // ============ myList ============

    @Test
    @DisplayName("myList:带日期范围过滤,正确返回订单(简化为验证调用与返回)")
    void myList_带日期范围_正确过滤() {
        // given
        Long userId = 3003L;
        TOrder o1 = buildOrder("M001", OrderConstants.STATUS_FINISHED, 800, 800);
        Page<TOrder> page = buildPage(List.of(o1), 1L);

        when(orderMapper.selectPage(any(Page.class), any(LambdaQueryWrapper.class))).thenReturn(page);
        when(orderItemMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(Collections.emptyList());

        OrderQueryDTO dto = new OrderQueryDTO();
        dto.setStartDate("2026-01-01 00:00:00");
        dto.setEndDate("2026-06-30 23:59:59");

        // when
        PageResult<OrderListVO> result = orderQueryService.myList(userId, dto);

        // then:selectPage 调用一次,返回对应订单
        verify(orderMapper, times(1)).selectPage(any(Page.class), any(LambdaQueryWrapper.class));
        assertEquals(1, result.getRecords().size());
        assertEquals("M001", result.getRecords().get(0).getOrderNo());
        assertEquals(1L, result.getTotal());
    }

    // ============ 辅助方法 ============

    private TOrder buildOrder(String orderNo, int status, int totalAmount, int payAmount) {
        TOrder order = new TOrder();
        order.setOrderNo(orderNo);
        order.setStatus(status);
        order.setTotalAmount(totalAmount);
        order.setPayAmount(payAmount);
        order.setCreateTime(LocalDateTime.now());
        return order;
    }

    private Page<TOrder> buildPage(List<TOrder> records, long total) {
        Page<TOrder> page = new Page<>(1, 20);
        page.setRecords(new ArrayList<>(records));
        page.setTotal(total);
        return page;
    }
}
