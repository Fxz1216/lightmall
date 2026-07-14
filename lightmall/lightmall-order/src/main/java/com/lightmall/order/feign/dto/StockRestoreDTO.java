package com.lightmall.order.feign.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 库存回滚 DTO(Feign 契约)
 *
 * <p>对齐 inventory-service 的 StockRestoreDTO。订单取消/超时未支付时调用,
 * 回滚 Redis 预扣库存并加回 DB。</p>
 *
 * <p>接口:POST /inventory/restore</p>
 */
@Data
public class StockRestoreDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @NotNull(message = "skuId 不能为空")
    private Long skuId;

    @NotNull(message = "quantity 不能为空")
    @Min(value = 1, message = "回滚数量至少为 1")
    private Integer quantity;

    @NotBlank(message = "orderNo 不能为空")
    private String orderNo;
}
