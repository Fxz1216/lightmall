package com.lightmall.coupon.service;

import com.lightmall.common.result.PageResult;
import com.lightmall.coupon.model.vo.UsableCouponVO;
import com.lightmall.coupon.model.vo.UserCouponVO;

import java.util.List;

/**
 * 优惠券查询服务
 */
public interface CouponQueryService {

    /**
     * 我的优惠券(按状态分页)
     *
     * @param userId 用户 ID
     * @param status 券状态:0-未使用,1-已使用,2-已过期;null 查全部
     * @param page   页码
     * @param size   每页条数
     * @return 分页结果
     */
    PageResult<UserCouponVO> myCoupons(Long userId, Integer status, int page, int size);

    /**
     * 下单时查询可用优惠券
     *
     * <p>条件:user_id = 当前用户 且 status = 0(未使用) 且 expire_time &gt; now,
     * 并按当前下单金额实时计算优惠金额。</p>
     *
     * @param userId 用户 ID
     * @param amount 订单金额(分)
     * @return 可用券列表(含计算后的优惠金额)
     */
    List<UsableCouponVO> getUsable(Long userId, Integer amount);
}
