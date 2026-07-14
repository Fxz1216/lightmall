package com.lightmall.inventory.model.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 库存预扣 DTO
 *
 * <p>下单/秒杀时调用,Redis Lua 原子预扣库存。</p>
 */
@Data
public class StockDeductDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** SKU ID */
    @NotNull(message = "skuId 不能为空")
    private Long skuId;

    /** 扣减数量 */
    @NotNull(message = "quantity 不能为空")
    @Min(value = 1, message = "扣减数量至少为 1")
    private Integer quantity;

    /** 订单号(用于关联预扣记录,保证幂等) */
    @NotBlank(message = "orderNo 不能为空")
    private String orderNo;
}
