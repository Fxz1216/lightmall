package com.lightmall.coupon.model.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 优惠券领取请求 DTO
 *
 * <p>领券接口路径参数即 templateId,此 DTO 主要用于批量领取等场景的请求体封装。</p>
 */
@Data
public class CouponReceiveDTO {

    /** 优惠券模板 ID */
    @NotNull(message = "优惠券模板 ID 不能为空")
    private Long templateId;
}
