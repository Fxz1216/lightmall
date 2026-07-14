package com.lightmall.inventory.model.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 库存回滚 DTO
 *
 * <p>订单超时未支付/取消时调用,回滚 Redis 预扣库存并加回 DB。</p>
 */
@Data
public class StockRestoreDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** SKU ID */
    @NotNull(message = "skuId 不能为空")
    private Long skuId;

    /** 回滚数量 */
    @NotNull(message = "quantity 不能为空")
    @Min(value = 1, message = "回滚数量至少为 1")
    private Integer quantity;

    /** 订单号(用于定位预扣记录) */
    @NotBlank(message = "orderNo 不能为空")
    private String orderNo;
}
