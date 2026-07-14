package com.lightmall.order.controller;

import com.lightmall.common.result.PageResult;
import com.lightmall.common.result.Result;
import com.lightmall.order.model.dto.OrderQueryDTO;
import com.lightmall.order.model.vo.OrderDetailVO;
import com.lightmall.order.model.vo.OrderListVO;
import com.lightmall.order.service.OrderQueryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 商家端订单 Controller
 *
 * <p>对应商家后台订单管理接口(均需登录):
 * <ul>
 *   <li>GET /shop/order/list 商家订单列表</li>
 *   <li>GET /shop/order/{orderNo} 订单详情(商家可查任意订单)</li>
 *   <li>PUT /shop/order/{orderNo}/deliver 商家发货</li>
 * </ul>
 * </p>
 *
 * <p>说明:TOrder 实体当前无 shopId 字段,列表暂不按店铺过滤,
 * 商家/管理员可见全量订单。</p>
 */
@Slf4j
@RestController
@RequestMapping("/shop/order")
@RequiredArgsConstructor
public class ShopOrderController {

    private final OrderQueryService orderQueryService;

    /** 商家订单列表(分页,暂返回全量) */
    @GetMapping("/list")
    public Result<PageResult<OrderListVO>> list(@ModelAttribute OrderQueryDTO dto) {
        return Result.success(orderQueryService.adminList(dto));
    }

    /** 订单详情(不校验归属,商家可查任意订单) */
    @GetMapping("/{orderNo}")
    public Result<OrderDetailVO> detail(@PathVariable String orderNo) {
        return Result.success(orderQueryService.adminDetail(orderNo));
    }

    /** 商家发货(待发货 → 待收货) */
    @PutMapping("/{orderNo}/deliver")
    public Result<Void> deliver(@PathVariable String orderNo,
                                @RequestParam String deliveryCompany,
                                @RequestParam String deliveryNo) {
        orderQueryService.deliver(orderNo, deliveryCompany, deliveryNo);
        return Result.success();
    }
}
