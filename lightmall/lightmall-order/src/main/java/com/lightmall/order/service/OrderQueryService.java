package com.lightmall.order.service;

import com.lightmall.common.result.PageResult;
import com.lightmall.order.model.dto.OrderQueryDTO;
import com.lightmall.order.model.vo.OrderDetailVO;
import com.lightmall.order.model.vo.OrderListVO;

/**
 * 订单查询服务
 */
public interface OrderQueryService {

    /**
     * 我的订单列表(分页)
     */
    PageResult<OrderListVO> myList(Long userId, OrderQueryDTO dto);

    /**
     * 订单详情
     */
    OrderDetailVO detail(Long userId, String orderNo);

    /**
     * 管理员/商家订单列表(分页,不过滤 userId,查全部订单)
     *
     * <p>TOrder 当前无 shopId,暂返回全量订单。</p>
     */
    PageResult<OrderListVO> adminList(OrderQueryDTO dto);

    /**
     * 管理员/商家订单详情(不校验归属,可查任意订单)
     */
    OrderDetailVO adminDetail(String orderNo);

    /**
     * 商家发货(待发货 → 待收货)
     *
     * <p>校验订单状态为待发货(1),写入物流公司与单号,流转状态至待收货(2),并记录操作日志。</p>
     *
     * @param orderNo         订单号
     * @param deliveryCompany 物流公司
     * @param deliveryNo      物流单号
     */
    void deliver(String orderNo, String deliveryCompany, String deliveryNo);
}
