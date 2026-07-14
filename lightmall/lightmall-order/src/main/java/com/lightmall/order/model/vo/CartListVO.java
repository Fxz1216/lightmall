package com.lightmall.order.model.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 购物车列表 VO
 *
 * <p>对应接口:GET /cart/list。聚合用户购物车所有项及实时金额。</p>
 */
@Data
public class CartListVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 购物车项列表 */
    private List<CartItemVO> items;

    /** 总数量(所有项 quantity 之和) */
    private Integer totalQuantity;

    /** 商品总金额(分,所有项小计之和) */
    private Integer totalAmount;

    /** 选中项金额(分,仅选中项小计之和) */
    private Integer selectedAmount;
}
