package com.lightmall.order.controller;

import com.lightmall.common.context.UserContext;
import com.lightmall.common.result.PageResult;
import com.lightmall.common.result.Result;
import com.lightmall.order.constant.OrderConstants;
import com.lightmall.order.model.dto.OrderQueryDTO;
import com.lightmall.order.model.dto.OrderSubmitDTO;
import com.lightmall.order.model.vo.OrderDetailVO;
import com.lightmall.order.model.vo.OrderListVO;
import com.lightmall.order.model.vo.OrderSubmitVO;
import com.lightmall.order.service.OrderCancelService;
import com.lightmall.order.service.OrderQueryService;
import com.lightmall.order.service.OrderStateMachine;
import com.lightmall.order.service.OrderSubmitService;
import jakarta.validation.Valid;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 订单 Controller
 *
 * <p>对应接口文档第五节(用户侧):
 * <ul>
 *   <li>4.6 POST /order/submit 提交订单</li>
 *   <li>4.7 GET /order/list 我的订单</li>
 *   <li>4.8 GET /order/{orderNo} 订单详情</li>
 *   <li>4.9 PUT /order/{orderNo}/cancel 取消订单</li>
 *   <li>4.10 PUT /order/{orderNo}/confirm 确认收货</li>
 * </ul>
 * </p>
 */
@RestController
@RequestMapping("/order")
@RequiredArgsConstructor
public class OrderController {

    private final OrderSubmitService orderSubmitService;
    private final OrderQueryService orderQueryService;
    private final OrderCancelService orderCancelService;
    private final OrderStateMachine orderStateMachine;

    /** 4.6 提交订单 */
    @PostMapping("/submit")
    public Result<OrderSubmitVO> submit(@Valid @RequestBody OrderSubmitDTO dto) {
        Long userId = UserContext.requireUserId();
        return Result.success(orderSubmitService.submit(userId, dto));
    }

    /** 4.7 我的订单列表(分页) */
    @GetMapping("/list")
    public Result<PageResult<OrderListVO>> list(@ModelAttribute OrderQueryDTO dto) {
        Long userId = UserContext.requireUserId();
        return Result.success(orderQueryService.myList(userId, dto));
    }

    /** 管理员全局订单列表(分页,不过滤 userId) */
    @GetMapping("/admin/list")
    public Result<PageResult<OrderListVO>> adminList(@ModelAttribute OrderQueryDTO dto) {
        return Result.success(orderQueryService.adminList(dto));
    }

    /** 4.8 订单详情 */
    @GetMapping("/{orderNo}")
    public Result<OrderDetailVO> detail(@PathVariable String orderNo) {
        Long userId = UserContext.requireUserId();
        return Result.success(orderQueryService.detail(userId, orderNo));
    }

    /** 4.9 取消订单(仅待支付可取消) */
    @PutMapping("/{orderNo}/cancel")
    public Result<Void> cancel(@PathVariable String orderNo,
                               @RequestParam(required = false) String reason) {
        Long userId = UserContext.requireUserId();
        orderCancelService.cancel(userId, orderNo, reason == null ? "用户主动取消" : reason);
        return Result.success();
    }

    /** 4.10 确认收货(待收货 → 已完成) */
    @PutMapping("/{orderNo}/confirm")
    public Result<Void> confirm(@PathVariable String orderNo) {
        Long userId = UserContext.requireUserId();
        // 先校验订单归属(详情查询内部校验 userId),再执行状态流转
        orderQueryService.detail(userId, orderNo);
        orderStateMachine.transition(orderNo, OrderConstants.STATUS_FINISHED,
                OrderConstants.OPERATE_USER, userId, "用户确认收货");
        return Result.success();
    }

    /** 支付回调(支付服务通过 Feign 调用,不需要登录) */
    @PutMapping("/{orderNo}/pay-callback")
    public Result<Void> payCallback(@PathVariable String orderNo, @RequestBody Map<String, Object> body) {
        Integer payMethod = body.get("payMethod") == null ? null : Integer.valueOf(body.get("payMethod").toString());
        String tradeNo = body.get("tradeNo") == null ? null : body.get("tradeNo").toString();
        orderStateMachine.paySuccess(orderNo, payMethod, tradeNo);
        return Result.success();
    }

    /** 秒杀专用建单(由 seckill-service 通过 Feign 调用,不需要登录) */
    @PostMapping("/seckill/submit")
    public Result<Void> submitSeckill(@RequestBody Map<String, Object> body) {
        orderSubmitService.submitSeckill(body);
        return Result.success();
    }
}
