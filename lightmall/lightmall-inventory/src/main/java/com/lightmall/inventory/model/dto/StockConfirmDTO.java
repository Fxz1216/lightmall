package com.lightmall.inventory.model.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 库存确认扣减 DTO
 *
 * <p>支付成功后调用,将预扣库存正式落库(DB 扣减)。</p>
 */
@Data
public class StockConfirmDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** SKU ID */
    @NotNull(message = "skuId 不能为空")
    private Long skuId;

    /** 确认扣减数量 */
    @NotNull(message = "quantity 不能为空")
    @Min(value = 1, message = "确认数量至少为 1")
    private Integer quantity;

    /** 订单号(用于定位预扣记录) */
    @NotBlank(message = "orderNo 不能为空")
    private String orderNo;
}
