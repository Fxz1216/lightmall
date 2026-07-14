package com.lightmall.payment.controller;

import com.lightmall.common.context.UserContext;
import com.lightmall.common.result.Result;
import com.lightmall.payment.model.dto.PaymentCreateDTO;
import com.lightmall.payment.model.vo.PaymentCreateVO;
import com.lightmall.payment.model.vo.PaymentStatusVO;
import com.lightmall.payment.service.PaymentCreateService;
import com.lightmall.payment.service.PaymentMockService;
import com.lightmall.payment.service.PaymentQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/** 支付控制器 - 对应接口文档 7.1-7.4 */
@RestController
@RequestMapping("/payment")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentCreateService createService;
    private final PaymentMockService mockService;
    private final PaymentQueryService queryService;

    /** 7.1 创建支付 */
    @PostMapping("/create")
    public Result<PaymentCreateVO> create(@RequestBody @jakarta.validation.Valid PaymentCreateDTO dto) {
        Long userId = UserContext.getUserId();
        return Result.success(createService.create(userId, dto));
    }

    /** 7.2 模拟支付(用户点确认支付) */
    @GetMapping("/mock/pay")
    public Result<String> mockPay(@RequestParam String paymentNo) {
        mockService.mockPay(paymentNo);
        return Result.success("支付成功");
    }

    /** 7.3 支付回调(模拟第三方回调) */
    @PostMapping("/callback/{channel}")
    public Result<String> callback(@PathVariable String channel, @RequestParam String paymentNo,
                                   @RequestParam(required = false) String tradeNo) {
        // 简化:直接调 mockPay
        mockService.mockPay(paymentNo);
        return Result.success("回调处理成功");
    }

    /** 7.4 查询支付状态 */
    @GetMapping("/status/{paymentNo}")
    public Result<PaymentStatusVO> status(@PathVariable String paymentNo) {
        return Result.success(queryService.getStatus(paymentNo));
    }

    /** 按订单号查支付状态 */
    @GetMapping("/status/order/{orderNo}")
    public Result<PaymentStatusVO> statusByOrder(@PathVariable String orderNo) {
        return Result.success(queryService.getByOrderNo(orderNo));
    }
}
