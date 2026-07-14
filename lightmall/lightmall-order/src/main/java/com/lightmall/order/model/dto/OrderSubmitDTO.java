package com.lightmall.order.model.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 提交订单 DTO
 *
 * <p>对应接口:POST /order/submit</p>
 */
@Data
public class OrderSubmitDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 收货地址 ID(下单时快照保存) */
    @NotNull(message = "收货地址不能为空")
    private Long addressId;

    /** 使用的用户券 ID(可选,不传表示不使用优惠券) */
    private Long couponId;

    /** 买家备注 */
    private String buyerRemark;

    /** 参与下单的购物车项 ID 列表 */
    @NotEmpty(message = "请至少选择一件商品")
    private List<Long> cartIds;
}
