package com.lightmall.coupon.service.impl;

import com.lightmall.coupon.constant.CouponConstants;
import com.lightmall.coupon.model.vo.UsableCouponVO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * 优惠券金额计算服务单元测试
 *
 * <p>覆盖满减/折扣/直减三种券型的优惠计算,以及最优券选取逻辑。</p>
 */
class CouponCalcServiceTest {

    private final CouponCalcServiceImpl couponCalcService = new CouponCalcServiceImpl();

    // ============ calcDiscount:满减券 ============

    @Test
    @DisplayName("满减券:订单金额达到门槛,返回优惠值")
    void calcDiscount_fullReduction_meetThreshold() {
        // 满 100 元减 20 元(单位:分)
        int discount = couponCalcService.calcDiscount(
                CouponConstants.TYPE_FULL_REDUCTION, 2000, 10000, 15000);
        assertEquals(2000, discount);
    }

    @Test
    @DisplayName("满减券:订单金额未达门槛,返回 0")
    void calcDiscount_fullReduction_belowThreshold() {
        int discount = couponCalcService.calcDiscount(
                CouponConstants.TYPE_FULL_REDUCTION, 2000, 10000, 8000);
        assertEquals(0, discount);
    }

    // ============ calcDiscount:折扣券 ============

    @Test
    @DisplayName("折扣券:discountValue=90(9 折),优惠 = 金额 × 10 / 100")
    void calcDiscount_discount_ninetyPercent() {
        // 9 折:100 元订单优惠 10 元
        int discount = couponCalcService.calcDiscount(
                CouponConstants.TYPE_DISCOUNT, 90, 0, 10000);
        assertEquals(1000, discount);
    }

    @Test
    @DisplayName("折扣券:discountValue=50(5 折),优惠 = 金额 × 50 / 100")
    void calcDiscount_discount_half() {
        int discount = couponCalcService.calcDiscount(
                CouponConstants.TYPE_DISCOUNT, 50, 0, 10000);
        assertEquals(5000, discount);
    }

    // ============ calcDiscount:直减券 ============

    @Test
    @DisplayName("直减券:直接扣减 discountValue")
    void calcDiscount_direct() {
        // 直减 10 元
        int discount = couponCalcService.calcDiscount(
                CouponConstants.TYPE_DIRECT, 1000, 0, 5000);
        assertEquals(1000, discount);
    }

    @Test
    @DisplayName("未知券型:返回 0")
    void calcDiscount_unknownType() {
        int discount = couponCalcService.calcDiscount(99, 1000, 0, 5000);
        assertEquals(0, discount);
    }

    // ============ calcBestCoupon:最优券选取 ============

    @Test
    @DisplayName("最优券:从多张券中选取优惠最大的")
    void calcBestCoupon_returnsMax() {
        UsableCouponVO c1 = UsableCouponVO.builder()
                .userCouponId(1L).type(CouponConstants.TYPE_FULL_REDUCTION)
                .discountValue(2000).thresholdAmount(10000).build(); // 满100减20 → 2000
        UsableCouponVO c2 = UsableCouponVO.builder()
                .userCouponId(2L).type(CouponConstants.TYPE_DIRECT)
                .discountValue(3000).thresholdAmount(0).build(); // 直减30 → 3000
        UsableCouponVO c3 = UsableCouponVO.builder()
                .userCouponId(3L).type(CouponConstants.TYPE_DISCOUNT)
                .discountValue(90).thresholdAmount(0).build(); // 9折 → 1000
        List<UsableCouponVO> coupons = Arrays.asList(c1, c2, c3);

        UsableCouponVO best = couponCalcService.calcBestCoupon(coupons, 10000);
        assertEquals(2L, best.getUserCouponId());
        assertEquals(3000, best.getDiscountAmount());
    }

    @Test
    @DisplayName("最优券:列表为空返回 null")
    void calcBestCoupon_empty() {
        assertNull(couponCalcService.calcBestCoupon(Collections.emptyList(), 10000));
        assertNull(couponCalcService.calcBestCoupon(null, 10000));
    }
}
