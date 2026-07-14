package com.lightmall.coupon.service;

import com.lightmall.coupon.model.vo.CouponTemplateVO;

import java.util.List;

/**
 * 优惠券模板服务
 */
public interface CouponTemplateService {

    /**
     * 领券中心:查询可领取的优惠券模板列表
     *
     * <p>条件:状态启用(status=1)且当前时间在 [start_time, end_time] 内,剩余库存 > 0。</p>
     *
     * @return 可领取模板列表
     */
    List<CouponTemplateVO> getAvailable();
}
