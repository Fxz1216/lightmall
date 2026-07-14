package com.lightmall.order.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lightmall.common.exception.BizException;
import com.lightmall.common.result.Result;
import com.lightmall.common.result.ResultCode;
import com.lightmall.order.feign.CouponFeignClient;
import com.lightmall.order.feign.ProductFeignClient;
import com.lightmall.order.feign.vo.SkuRealtimeVO;
import com.lightmall.order.feign.vo.UsableCouponVO;
import com.lightmall.order.mapper.CartMapper;
import com.lightmall.order.model.dto.CartAddDTO;
import com.lightmall.order.model.dto.CartUpdateDTO;
import com.lightmall.order.model.entity.Cart;
import com.lightmall.order.model.vo.AddressSnapshotVO;
import com.lightmall.order.model.vo.CartItemVO;
import com.lightmall.order.model.vo.CartListVO;
import com.lightmall.order.model.vo.CheckoutVO;
import com.lightmall.order.service.CartService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 购物车服务实现
 *
 * <p>购物车数据落 DB(cart 表),展示与结算时通过 Feign 调 product-service 获取 SKU
 * 实时价格/库存,保证展示与下单金额一致。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CartServiceImpl implements CartService {

    private final CartMapper cartMapper;
    private final ProductFeignClient productFeignClient;
    private final CouponFeignClient couponFeignClient;

    /** 默认运费(分),从 application.yml 读取 */
    @Value("${lightmall.order.freight-amount:1000}")
    private Integer freightAmount;

    @Override
    public Long add(Long userId, CartAddDTO dto) {
        // 1. Feign 查 SKU 实时信息,校验上架与库存
        SkuRealtimeVO sku = requireSkuRealtime(dto.getSkuId());
        if (sku.getStatus() == null || sku.getStatus() != 1) {
            throw new BizException(ResultCode.PRODUCT_OFF_SHELF);
        }
        if (sku.getStock() == null || sku.getStock() < dto.getQuantity()) {
            throw new BizException(ResultCode.STOCK_INSUFFICIENT);
        }

        // 2. 查是否已在购物车(user_id + sku_id 唯一键)
        Cart exist = cartMapper.selectOne(new LambdaQueryWrapper<Cart>()
                .eq(Cart::getUserId, userId)
                .eq(Cart::getSkuId, dto.getSkuId()));

        if (exist != null) {
            // 累加数量
            exist.setQuantity(exist.getQuantity() + dto.getQuantity());
            // 重新校验累加后数量不超过库存
            if (exist.getQuantity() > sku.getStock()) {
                throw new BizException(ResultCode.STOCK_INSUFFICIENT);
            }
            cartMapper.updateById(exist);
            log.debug("[购物车] 累加数量 userId={} skuId={} quantity={}", userId, dto.getSkuId(), exist.getQuantity());
            return exist.getId();
        } else {
            Cart cart = new Cart();
            cart.setUserId(userId);
            cart.setSkuId(dto.getSkuId());
            cart.setQuantity(dto.getQuantity());
            cart.setSelected(1);
            cartMapper.insert(cart);
            log.debug("[购物车] 新增 userId={} skuId={} quantity={}", userId, dto.getSkuId(), dto.getQuantity());
            return cart.getId();
        }
    }

    @Override
    public CartListVO list(Long userId) {
        List<Cart> carts = cartMapper.selectList(new LambdaQueryWrapper<Cart>()
                .eq(Cart::getUserId, userId)
                .orderByDesc(Cart::getId));

        List<CartItemVO> items = new ArrayList<>(carts.size());
        int totalQuantity = 0;
        int totalAmount = 0;
        int selectedAmount = 0;

        for (Cart cart : carts) {
            CartItemVO vo = new CartItemVO();
            vo.setId(cart.getId());
            vo.setSkuId(cart.getSkuId());
            vo.setQuantity(cart.getQuantity());
            vo.setSelected(cart.getSelected());
            // 实时价格/库存/商品信息
            SkuRealtimeVO sku = requireSkuRealtime(cart.getSkuId());
            vo.setPrice(sku.getPrice());
            vo.setStock(sku.getStock());
            vo.setSpuName(sku.getSpuName() != null ? sku.getSpuName() : "");
            vo.setSkuSpec(sku.getSkuSpec() != null ? sku.getSkuSpec() : "");
            vo.setSkuImage(sku.getSkuImage() != null ? sku.getSkuImage() : "");

            int subtotal = sku.getPrice() * cart.getQuantity();
            vo.setSubtotal(subtotal);

            items.add(vo);
            totalQuantity += cart.getQuantity();
            totalAmount += subtotal;
            if (cart.getSelected() != null && cart.getSelected() == 1) {
                selectedAmount += subtotal;
            }
        }

        CartListVO result = new CartListVO();
        result.setItems(items);
        result.setTotalQuantity(totalQuantity);
        result.setTotalAmount(totalAmount);
        result.setSelectedAmount(selectedAmount);
        return result;
    }

    @Override
    public void update(Long userId, Long cartId, CartUpdateDTO dto) {
        Cart cart = requireOwnedCart(userId, cartId);
        if (dto.getQuantity() != null) {
            // 数量变更时校验库存
            SkuRealtimeVO sku = requireSkuRealtime(cart.getSkuId());
            if (dto.getQuantity() > sku.getStock()) {
                throw new BizException(ResultCode.STOCK_INSUFFICIENT);
            }
            cart.setQuantity(dto.getQuantity());
        }
        if (dto.getSelected() != null) {
            cart.setSelected(dto.getSelected());
        }
        cartMapper.updateById(cart);
    }

    @Override
    public void delete(Long userId, Long cartId) {
        requireOwnedCart(userId, cartId);
        cartMapper.deleteById(cartId);
    }

    @Override
    public CheckoutVO checkout(Long userId, Long addressId, Long couponId, String cartIdsStr) {
        // 1. 查购物车: 如有 cartIds 参数则按 ID 查,否则按 selected=1 查
        List<Cart> carts;
        if (cartIdsStr != null && !cartIdsStr.isEmpty()) {
            List<Long> cartIdList = java.util.Arrays.stream(cartIdsStr.split(","))
                    .map(String::trim).filter(s -> !s.isEmpty())
                    .map(Long::parseLong).toList();
            if (cartIdList.isEmpty()) {
                throw new BizException(ResultCode.BAD_REQUEST, "购物车参数为空");
            }
            carts = cartMapper.selectList(new LambdaQueryWrapper<Cart>()
                    .eq(Cart::getUserId, userId)
                    .in(Cart::getId, cartIdList)
                    .orderByDesc(Cart::getId));
        } else {
            carts = cartMapper.selectList(new LambdaQueryWrapper<Cart>()
                    .eq(Cart::getUserId, userId)
                    .eq(Cart::getSelected, 1)
                    .orderByDesc(Cart::getId));
        }
        if (carts.isEmpty()) {
            throw new BizException(ResultCode.BAD_REQUEST, "购物车没有选中商品");
        }

        // 2. 聚合 SKU 实时信息,计算总金额
        List<CartItemVO> items = new ArrayList<>(carts.size());
        int totalAmount = 0;
        for (Cart cart : carts) {
            SkuRealtimeVO sku = requireSkuRealtime(cart.getSkuId());
            CartItemVO vo = new CartItemVO();
            vo.setId(cart.getId());
            vo.setSkuId(cart.getSkuId());
            vo.setQuantity(cart.getQuantity());
            vo.setSelected(1);
            vo.setPrice(sku.getPrice());
            vo.setStock(sku.getStock());
            vo.setSpuName(sku.getSpuName() != null ? sku.getSpuName() : "");
            vo.setSkuSpec(sku.getSkuSpec() != null ? sku.getSkuSpec() : "");
            vo.setSkuImage(sku.getSkuImage() != null ? sku.getSkuImage() : "");
            int subtotal = sku.getPrice() * cart.getQuantity();
            vo.setSubtotal(subtotal);
            items.add(vo);
            totalAmount += subtotal;
        }

        // 3. 查可用券(Feign 调 coupon-service)
        List<UsableCouponVO> usableCoupons = new ArrayList<>();
        try {
            Result<List<UsableCouponVO>> resp = couponFeignClient.getUsableCoupons(totalAmount);
            if (resp != null && resp.isSuccess() && resp.getData() != null) {
                usableCoupons = resp.getData();
            }
        } catch (Exception e) {
            log.warn("[结算] 调用 coupon-service 查可用券失败,降级忽略: {}", e.getMessage());
        }

        // 4. 计算优惠金额:若指定了 couponId,取该券的 discountAmount
        int discountAmount = 0;
        if (couponId != null) {
            for (UsableCouponVO uc : usableCoupons) {
                if (couponId.equals(uc.getUserCouponId())) {
                    discountAmount = uc.getDiscountAmount() == null ? 0 : uc.getDiscountAmount();
                    break;
                }
            }
            if (discountAmount == 0) {
                // 指定券不可用
                throw new BizException(ResultCode.COUPON_NOT_AVAILABLE);
            }
        }

        int payAmount = totalAmount - discountAmount + freightAmount;

        // 5. 组装结果
        CheckoutVO vo = new CheckoutVO();
        AddressSnapshotVO addr = new AddressSnapshotVO();
        addr.setAddressId(addressId);
        vo.setAddressSnapshot(addr);
        vo.setItems(items);
        vo.setTotalAmount(totalAmount);
        vo.setDiscountAmount(discountAmount);
        vo.setFreightAmount(freightAmount);
        vo.setPayAmount(payAmount);
        vo.setUsableCoupons(usableCoupons);
        return vo;
    }

    // ============ 内部工具 ============

    /** 查 SKU 实时信息,Feign 失败或数据为空抛业务异常 */
    private SkuRealtimeVO requireSkuRealtime(Long skuId) {
        Result<SkuRealtimeVO> resp = productFeignClient.getSkuRealtime(skuId);
        if (resp == null || !resp.isSuccess() || resp.getData() == null) {
            throw new BizException(ResultCode.NOT_FOUND, "SKU 不存在或商品服务异常,skuId=" + skuId);
        }
        return resp.getData();
    }

    /** 查购物车项并校验归属当前用户 */
    private Cart requireOwnedCart(Long userId, Long cartId) {
        Cart cart = cartMapper.selectById(cartId);
        if (cart == null || !userId.equals(cart.getUserId())) {
            throw new BizException(ResultCode.NOT_FOUND, "购物车项不存在");
        }
        return cart;
    }
}
