package com.lightmall.coupon.controller;

import com.lightmall.common.context.UserContext;
import com.lightmall.common.result.PageResult;
import com.lightmall.common.result.Result;
import com.lightmall.coupon.model.vo.CouponTemplateVO;
import com.lightmall.coupon.model.vo.UsableCouponVO;
import com.lightmall.coupon.model.vo.UserCouponVO;
import com.lightmall.coupon.service.CouponQueryService;
import com.lightmall.coupon.service.CouponReceiveService;
import com.lightmall.coupon.service.CouponTemplateService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 优惠券接口 - 对应接口文档第七节
 *
 * <p>领券中心(公开)/ 领取优惠券 / 我的优惠券 / 下单可用券查询。</p>
 */
@Slf4j
@RestController
@RequestMapping("/coupon")
@RequiredArgsConstructor
public class CouponController {

    private final CouponTemplateService couponTemplateService;
    private final CouponReceiveService couponReceiveService;
    private final CouponQueryService couponQueryService;

    /**
     * 5.1 领券中心 - 可领取的优惠券模板列表
     */
    @GetMapping("/available")
    public Result<List<CouponTemplateVO>> available() {
        List<CouponTemplateVO> list = couponTemplateService.getAvailable();
        return Result.success(list);
    }

    /**
     * 5.2 领取优惠券(Lua 原子扣减防超领)
     */
    @PostMapping("/receive/{templateId}")
    public Result<Void> receive(@PathVariable Long templateId) {
        Long userId = UserContext.requireUserId();
        couponReceiveService.receive(userId, templateId);
        return Result.success();
    }

    /**
     * 5.3 我的优惠券(按状态分页)
     */
    @GetMapping("/my")
    public Result<PageResult<UserCouponVO>> my(
            @RequestParam(required = false) Integer status,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size) {
        Long userId = UserContext.requireUserId();
        PageResult<UserCouponVO> result = couponQueryService.myCoupons(userId, status, page, size);
        return Result.success(result);
    }

    /**
     * 5.4 下单时可用券列表
     */
    @GetMapping("/usable")
    public Result<List<UsableCouponVO>> usable(@RequestParam Integer amount) {
        Long userId = UserContext.requireUserId();
        List<UsableCouponVO> list = couponQueryService.getUsable(userId, amount);
        return Result.success(list);
    }
}
