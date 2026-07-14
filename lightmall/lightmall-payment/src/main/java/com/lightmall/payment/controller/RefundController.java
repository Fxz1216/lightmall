package com.lightmall.payment.controller;

import com.lightmall.common.context.UserContext;
import com.lightmall.common.result.Result;
import com.lightmall.payment.model.dto.RefundApplyDTO;
import com.lightmall.payment.model.vo.RefundStatusVO;
import com.lightmall.payment.service.RefundService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** 退款控制器 - 对应接口文档 7.5-7.6 */
@RestController
@RequestMapping("/payment")
@RequiredArgsConstructor
public class RefundController {

    private final RefundService refundService;

    /** 7.5 申请退款 */
    @PostMapping("/refund")
    public Result<Map<String, String>> refund(@RequestBody @jakarta.validation.Valid RefundApplyDTO dto) {
        Long userId = UserContext.getUserId();
        String refundNo = refundService.apply(userId, dto);
        return Result.success(Map.of("refundNo", refundNo));
    }

    /** 7.6 查询退款状态 */
    @GetMapping("/refund/{refundNo}")
    public Result<RefundStatusVO> refundStatus(@PathVariable String refundNo) {
        return Result.success(refundService.getStatus(refundNo));
    }

    /** 退款审批(模拟自动通过,实际由后台人工审批) */
    @PostMapping("/refund/{refundNo}/approve")
    public Result<Void> approve(@PathVariable String refundNo) {
        refundService.approve(refundNo);
        return Result.success();
    }
}
