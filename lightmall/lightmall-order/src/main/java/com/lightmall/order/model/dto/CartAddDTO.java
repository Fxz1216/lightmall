package com.lightmall.order.model.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 加入购物车 DTO
 *
 * <p>对应接口:POST /cart/add</p>
 */
@Data
public class CartAddDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** SKU ID */
    @NotNull(message = "skuId 不能为空")
    private Long skuId;

    /** 购买数量(默认 1) */
    @Min(value = 1, message = "购买数量至少为 1")
    private Integer quantity = 1;
}
