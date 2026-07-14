package com.lightmall.order.model.vo;

import com.lightmall.order.feign.vo.UsableCouponVO;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 结算预览 VO
 *
 * <p>对应接口:GET /cart/checkout?addressId=xxx&couponId=xxx。
 * 展示待结算商品、金额计算明细及可用优惠券列表,供前端确认下单。</p>
 */
@Data
public class CheckoutVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 收货地址快照(简化:仅含 addressId) */
    private AddressSnapshotVO addressSnapshot;

    /** 待结算商品列表 */
    private List<CartItemVO> items;

    /** 商品总金额(分) */
    private Integer totalAmount;

    /** 优惠金额(分) */
    private Integer discountAmount;

    /** 运费(分) */
    private Integer freightAmount;

    /** 实付金额(分) = totalAmount - discountAmount + freightAmount */
    private Integer payAmount;

    /** 可用优惠券列表(来自 coupon-service 实时计算) */
    private List<UsableCouponVO> usableCoupons;
}
