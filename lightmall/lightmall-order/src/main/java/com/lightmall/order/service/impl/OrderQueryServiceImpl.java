package com.lightmall.order.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lightmall.common.context.UserContext;
import com.lightmall.common.exception.BizException;
import com.lightmall.common.result.PageResult;
import com.lightmall.common.result.ResultCode;
import com.lightmall.common.util.JsonUtils;
import com.lightmall.order.constant.OrderConstants;
import com.lightmall.order.mapper.TOrderItemMapper;
import com.lightmall.order.mapper.TOrderLogMapper;
import com.lightmall.order.mapper.TOrderMapper;
import com.lightmall.order.model.dto.OrderQueryDTO;
import com.lightmall.order.model.entity.TOrder;
import com.lightmall.order.model.entity.TOrderItem;
import com.lightmall.order.model.entity.TOrderLog;
import com.lightmall.order.model.vo.AddressSnapshotVO;
import com.lightmall.order.model.vo.OrderDetailVO;
import com.lightmall.order.model.vo.OrderItemVO;
import com.lightmall.order.model.vo.OrderListVO;
import com.lightmall.order.model.vo.OrderLogVO;
import com.lightmall.order.service.OrderQueryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 订单查询服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderQueryServiceImpl implements OrderQueryService {

    private final TOrderMapper orderMapper;
    private final TOrderItemMapper orderItemMapper;
    private final TOrderLogMapper orderLogMapper;

    @Override
    public PageResult<OrderListVO> myList(Long userId, OrderQueryDTO dto) {
        return queryList(userId, dto);
    }

    @Override
    public PageResult<OrderListVO> adminList(OrderQueryDTO dto) {
        // TOrder 无 shopId,管理员/商家暂查全量订单
        return queryList(null, dto);
    }

    @Override
    public OrderDetailVO detail(Long userId, String orderNo) {
        return loadDetail(orderNo, userId, true);
    }

    @Override
    public OrderDetailVO adminDetail(String orderNo) {
        return loadDetail(orderNo, null, false);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deliver(String orderNo, String deliveryCompany, String deliveryNo) {
        // 1. 查订单
        TOrder order = orderMapper.selectOne(new LambdaQueryWrapper<TOrder>()
                .eq(TOrder::getOrderNo, orderNo));
        if (order == null) {
            throw new BizException(ResultCode.NOT_FOUND, "订单不存在");
        }

        // 2. 校验状态必须为待发货(1)
        Integer fromStatus = order.getStatus();
        if (!Integer.valueOf(OrderConstants.STATUS_UNSHIPPED).equals(fromStatus)) {
            throw new BizException(ResultCode.ORDER_STATUS_NOT_ALLOW, "订单状态不允许发货");
        }

        // 3. 写入物流信息并流转状态至待收货(2)
        order.setDeliveryCompany(deliveryCompany);
        order.setDeliveryNo(deliveryNo);
        order.setDeliveryTime(LocalDateTime.now());
        order.setStatus(OrderConstants.STATUS_UNRECEIVED);
        orderMapper.updateById(order);

        // 4. 写操作日志
        TOrderLog orderLog = new TOrderLog();
        orderLog.setOrderId(order.getId());
        orderLog.setUserId(order.getUserId());
        orderLog.setFromStatus(fromStatus);
        orderLog.setToStatus(OrderConstants.STATUS_UNRECEIVED);
        orderLog.setOperateType(OrderConstants.OPERATE_MERCHANT);
        orderLog.setOperatorId(UserContext.getUserId());
        orderLog.setRemark("商家发货");
        orderLogMapper.insert(orderLog);

        log.info("[发货] 订单 {} 已发货,物流公司={},物流单号={}", orderNo, deliveryCompany, deliveryNo);
    }

    // ============ 内部工具 ============

    /**
     * 列表查询通用逻辑。userId 为 null 时不过滤用户(管理员/商家全量查询)。
     */
    private PageResult<OrderListVO> queryList(Long userId, OrderQueryDTO dto) {
        LambdaQueryWrapper<TOrder> wrapper = new LambdaQueryWrapper<TOrder>()
                .orderByDesc(TOrder::getCreateTime);
        if (userId != null) {
            wrapper.eq(TOrder::getUserId, userId);
        }
        if (dto.getStatus() != null) {
            wrapper.eq(TOrder::getStatus, dto.getStatus());
        }
        // 按创建时间范围过滤(MySQL 自动解析字符串到 datetime)
        if (dto.getStartDate() != null && !dto.getStartDate().isBlank()) {
            wrapper.ge(TOrder::getCreateTime, dto.getStartDate());
        }
        if (dto.getEndDate() != null && !dto.getEndDate().isBlank()) {
            wrapper.le(TOrder::getCreateTime, dto.getEndDate());
        }

        IPage<TOrder> page = new Page<>(dto.getPage(), dto.getSize());
        IPage<TOrder> result = orderMapper.selectPage(page, wrapper);

        List<OrderListVO> records = new ArrayList<>(result.getRecords().size());
        for (TOrder order : result.getRecords()) {
            OrderListVO vo = toListVO(order);
            // 查简略明细(列表页只展示商品摘要)
            List<TOrderItem> items = orderItemMapper.selectList(new LambdaQueryWrapper<TOrderItem>()
                    .eq(TOrderItem::getOrderNo, order.getOrderNo()));
            List<OrderListVO.SimpleOrderItemVO> itemVOs = new ArrayList<>(items.size());
            for (TOrderItem item : items) {
                OrderListVO.SimpleOrderItemVO iv = new OrderListVO.SimpleOrderItemVO();
                iv.setSkuImage(item.getSkuImage());
                iv.setSpuName(item.getSpuName());
                iv.setSkuSpec(item.getSkuSpec());
                iv.setQuantity(item.getQuantity());
                iv.setUnitPrice(item.getUnitPrice());
                itemVOs.add(iv);
            }
            vo.setItems(itemVOs);
            records.add(vo);
        }

        return PageResult.of(result, records);
    }

    /**
     * 详情查询通用逻辑。checkOwnership=true 时校验订单归属(C 端),
     * 否则不校验(管理员/商家可查任意订单)。
     */
    private OrderDetailVO loadDetail(String orderNo, Long userId, boolean checkOwnership) {
        TOrder order = orderMapper.selectOne(new LambdaQueryWrapper<TOrder>()
                .eq(TOrder::getOrderNo, orderNo));
        if (order == null) {
            throw new BizException(ResultCode.NOT_FOUND, "订单不存在");
        }
        if (checkOwnership && !userId.equals(order.getUserId())) {
            throw new BizException(ResultCode.NOT_FOUND, "订单不存在");
        }

        OrderDetailVO vo = new OrderDetailVO();
        vo.setOrderNo(order.getOrderNo());
        vo.setUserId(order.getUserId());
        vo.setStatus(order.getStatus());
        vo.setStatusText(OrderConstants.statusText(order.getStatus()));
        vo.setTotalAmount(order.getTotalAmount());
        vo.setDiscountAmount(order.getDiscountAmount());
        vo.setFreightAmount(order.getFreightAmount());
        vo.setPayAmount(order.getPayAmount());
        vo.setPayType(order.getPayType());
        vo.setPayTime(order.getPayTime());
        vo.setPayTradeNo(order.getPayTradeNo());
        vo.setDeliveryNo(order.getDeliveryNo());
        vo.setDeliveryCompany(order.getDeliveryCompany());
        vo.setDeliveryTime(order.getDeliveryTime());
        vo.setReceiveTime(order.getReceiveTime());
        vo.setCloseTime(order.getCloseTime());
        vo.setCloseReason(order.getCloseReason());
        vo.setBuyerRemark(order.getBuyerRemark());
        vo.setCreateTime(order.getCreateTime());

        // 解析地址快照 JSON
        vo.setAddressSnapshot(parseAddressSnapshot(order.getAddressSnapshot()));

        // 查明细
        List<TOrderItem> items = orderItemMapper.selectList(new LambdaQueryWrapper<TOrderItem>()
                .eq(TOrderItem::getOrderId, order.getId()));
        List<OrderItemVO> itemVOs = new ArrayList<>(items.size());
        for (TOrderItem item : items) {
            OrderItemVO iv = new OrderItemVO();
            iv.setId(item.getId());
            iv.setSkuId(item.getSkuId());
            iv.setSpuId(item.getSpuId());
            iv.setSpuName(item.getSpuName());
            iv.setSkuSpec(item.getSkuSpec());
            iv.setSkuImage(item.getSkuImage());
            iv.setUnitPrice(item.getUnitPrice());
            iv.setQuantity(item.getQuantity());
            iv.setTotalPrice(item.getTotalPrice());
            itemVOs.add(iv);
        }
        vo.setItems(itemVOs);

        // 查日志(正序)
        List<TOrderLog> logs = orderLogMapper.selectList(new LambdaQueryWrapper<TOrderLog>()
                .eq(TOrderLog::getOrderId, order.getId())
                .orderByAsc(TOrderLog::getCreateTime));
        List<OrderLogVO> logVOs = new ArrayList<>(logs.size());
        for (TOrderLog log : logs) {
            OrderLogVO lv = new OrderLogVO();
            lv.setId(log.getId());
            lv.setFromStatus(log.getFromStatus());
            lv.setToStatus(log.getToStatus());
            lv.setOperateType(log.getOperateType());
            lv.setOperatorId(log.getOperatorId());
            lv.setRemark(log.getRemark());
            lv.setCreateTime(log.getCreateTime());
            logVOs.add(lv);
        }
        vo.setLogs(logVOs);

        return vo;
    }

    private OrderListVO toListVO(TOrder order) {
        OrderListVO vo = new OrderListVO();
        vo.setOrderNo(order.getOrderNo());
        vo.setStatus(order.getStatus());
        vo.setStatusText(OrderConstants.statusText(order.getStatus()));
        vo.setTotalAmount(order.getTotalAmount());
        vo.setPayAmount(order.getPayAmount());
        vo.setCreateTime(order.getCreateTime());
        return vo;
    }

    /** 解析地址快照 JSON,失败返回仅含 addressId 的空对象 */
    private AddressSnapshotVO parseAddressSnapshot(String json) {
        if (json == null || json.isBlank()) {
            return new AddressSnapshotVO();
        }
        try {
            return JsonUtils.fromJson(json, AddressSnapshotVO.class);
        } catch (Exception e) {
            log.warn("[订单详情] 地址快照解析失败: {}", e.getMessage());
            return new AddressSnapshotVO();
        }
    }
}
