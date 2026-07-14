package com.lightmall.coupon.service.impl;

import com.lightmall.coupon.constant.CouponConstants;
import com.lightmall.coupon.model.vo.UsableCouponVO;
import com.lightmall.coupon.service.CouponCalcService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 优惠券金额计算服务实现
 *
 * <p>计算规则:
 * <ul>
 *   <li>满减(type=1):订单金额 ≥ 门槛时优惠 discountValue,否则 0</li>
 *   <li>折扣(type=2):优惠 = 订单金额 × (100 - discountValue) / 100,discountValue=90 表示 9 折</li>
 *   <li>直减(type=3):优惠 = discountValue(不满足门槛也直接扣减)</li>
 * </ul>
 * </p>
 */
@Slf4j
@Service
public class CouponCalcServiceImpl implements CouponCalcService {

    @Override
    public int calcDiscount(Integer type, int discountValue, int thresholdAmount, int orderAmount) {
        if (type == null) {
            return 0;
        }
        switch (type) {
            case CouponConstants.TYPE_FULL_REDUCTION:
                // 满减:达到门槛才优惠
                if (orderAmount >= thresholdAmount) {
                    return discountValue;
                }
                return 0;
            case CouponConstants.TYPE_DISCOUNT:
                // 折扣:discountValue=90 表示 9 折,优惠 = 金额 × (100-折扣率) / 100
                return orderAmount * (100 - discountValue) / 100;
            case CouponConstants.TYPE_DIRECT:
                // 直减:直接扣减
                return discountValue;
            default:
                log.warn("[Calc] 未知优惠券类型 type={}", type);
                return 0;
        }
    }

    @Override
    public UsableCouponVO calcBestCoupon(List<UsableCouponVO> coupons, int amount) {
        if (coupons == null || coupons.isEmpty()) {
            return null;
        }
        UsableCouponVO best = null;
        int maxDiscount = 0;
        for (UsableCouponVO c : coupons) {
            // 若未预算优惠金额则实时计算
            int discount = c.getDiscountAmount() != null
                    ? c.getDiscountAmount()
                    : calcDiscount(c.getType(), c.getDiscountValue(), c.getThresholdAmount(), amount);
            if (discount > maxDiscount) {
                maxDiscount = discount;
                best = c;
            }
        }
        // 回填最优券优惠金额,便于前端展示
        if (best != null) {
            best.setDiscountAmount(maxDiscount);
        }
        return best;
    }
}
