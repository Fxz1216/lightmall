package com.lightmall.coupon.service;

import com.lightmall.coupon.constant.CouponConstants;
import com.lightmall.coupon.model.vo.UsableCouponVO;

import java.util.List;

/**
 * 优惠券金额计算服务
 *
 * <p>负责各类优惠券优惠金额的计算与最优券选取,供下单预览/可用券查询复用。</p>
 */
public interface CouponCalcService {

    /**
     * 构建优惠券优惠描述文案
     *
     * @param type            优惠券类型
     * @param discountValue   优惠值
     * @param thresholdAmount 使用门槛(分)
     * @return 描述文案,如"满100减20"、"9折"、"直减10元"
     */
    static String buildDiscountDesc(Integer type, int discountValue, int thresholdAmount) {
        if (type == null) {
            return "";
        }
        switch (type) {
            case CouponConstants.TYPE_FULL_REDUCTION:
                return "满" + (thresholdAmount / 100) + "减" + (discountValue / 100);
            case CouponConstants.TYPE_DISCOUNT:
                // discountValue=90 表示 9 折,90/10=9;85 表示 8.5 折
                double d = discountValue / 10.0;
                return (d == (long) d ? String.valueOf((long) d) : String.valueOf(d)) + "折";
            case CouponConstants.TYPE_DIRECT:
                return "直减" + (discountValue / 100) + "元";
            default:
                return "";
        }
    }

    /**
     * 计算单张券在指定订单金额下的优惠金额
     *
     * @param type            优惠券类型:1-满减,2-折扣,3-直减
     * @param discountValue   优惠值(满减/直减为分;折扣为折扣率,90 表示 9 折)
     * @param thresholdAmount 使用门槛(分)
     * @param orderAmount     订单金额(分)
     * @return 优惠金额(分),不满足条件返回 0
     */
    int calcDiscount(Integer type, int discountValue, int thresholdAmount, int orderAmount);

    /**
     * 从可用券列表中选取优惠金额最大的一张
     *
     * @param coupons 可用券列表(已含 discountAmount 或可计算)
     * @param amount  订单金额(分)
     * @return 最优券,列表为空返回 null
     */
    UsableCouponVO calcBestCoupon(List<UsableCouponVO> coupons, int amount);
}
