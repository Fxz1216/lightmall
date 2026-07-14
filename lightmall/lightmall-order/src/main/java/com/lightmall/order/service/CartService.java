package com.lightmall.order.service;

import com.lightmall.order.model.dto.CartAddDTO;
import com.lightmall.order.model.dto.CartUpdateDTO;
import com.lightmall.order.model.vo.CartListVO;
import com.lightmall.order.model.vo.CheckoutVO;

/**
 * 购物车服务
 */
public interface CartService {

    /**
     * 加入购物车(校验库存,已存在则累加数量)
     *
     * @return 购物车项 ID
     */
    Long add(Long userId, CartAddDTO dto);

    /**
     * 购物车列表(聚合 SKU 实时价格/库存)
     */
    CartListVO list(Long userId);

    /**
     * 修改购物车项(数量/选中状态)
     */
    void update(Long userId, Long cartId, CartUpdateDTO dto);

    /**
     * 删除购物车项
     */
    void delete(Long userId, Long cartId);

    /**
     * 结算预览(算金额、查可用券)
     *
     * @param userId    用户 ID
     * @param addressId 收货地址 ID
     * @param couponId  使用的用户券 ID(可选)
     */
    CheckoutVO checkout(Long userId, Long addressId, Long couponId, String cartIds);
}
