package com.lightmall.order.feign.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 库存预扣 DTO(Feign 契约)
 *
 * <p>对齐 inventory-service 的 StockDeductDTO。下单时调用,
 * Redis Lua 原子预扣库存,占位 30 分钟。</p>
 *
 * <p>接口:POST /inventory/deduct</p>
 */
@Data
public class StockDeductDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @NotNull(message = "skuId 不能为空")
    private Long skuId;

    @NotNull(message = "quantity 不能为空")
    @Min(value = 1, message = "扣减数量至少为 1")
    private Integer quantity;

    @NotBlank(message = "orderNo 不能为空")
    private String orderNo;
}
