package com.lightmall.order.model.dto;

import jakarta.validation.constraints.Min;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 修改购物车 DTO
 *
 * <p>对应接口:PUT /cart/{id}。quantity 与 selected 均可选,不传则不修改。</p>
 */
@Data
public class CartUpdateDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 购买数量 */
    @Min(value = 1, message = "购买数量至少为 1")
    private Integer quantity;

    /** 是否选中:0-否,1-是 */
    private Integer selected;
}
