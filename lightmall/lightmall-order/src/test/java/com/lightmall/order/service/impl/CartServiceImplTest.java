package com.lightmall.order.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lightmall.common.exception.BizException;
import com.lightmall.common.result.Result;
import com.lightmall.common.result.ResultCode;
import com.lightmall.order.feign.CouponFeignClient;
import com.lightmall.order.feign.ProductFeignClient;
import com.lightmall.order.feign.vo.SkuRealtimeVO;
import com.lightmall.order.mapper.CartMapper;
import com.lightmall.order.model.dto.CartAddDTO;
import com.lightmall.order.model.entity.Cart;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link CartServiceImpl} 单元测试
 *
 * <p>纯 Mockito 单元测试,不启动 Spring 容器,避免依赖 Nacos/MySQL/Redis。
 * 对 {@code @Value} 注入的 freightAmount 字段通过反射手动赋值。</p>
 */
@ExtendWith(MockitoExtension.class)
class CartServiceImplTest {

    @Mock
    private CartMapper cartMapper;

    @Mock
    private ProductFeignClient productFeignClient;

    @Mock
    private CouponFeignClient couponFeignClient;

    @InjectMocks
    private CartServiceImpl cartService;

    @BeforeEach
    void setUp() {
        // @Value("${lightmall.order.freight-amount:1000}") 字段手动注入
        ReflectionTestUtils.setField(cartService, "freightAmount", 1000);
    }

    // ============ add ============

    @Test
    @DisplayName("add:新 SKU,返回新购物车 ID")
    void add_新SKU_返回新购物车ID() {
        // given
        Long userId = 1001L;
        Long skuId = 2001L;
        CartAddDTO dto = new CartAddDTO();
        dto.setSkuId(skuId);
        dto.setQuantity(2);

        // SKU 上架且有库存
        when(productFeignClient.getSkuRealtime(skuId)).thenReturn(Result.success(buildSku(skuId, 1, 10)));
        // 购物车中不存在
        when(cartMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null);
        // mock insert 回填 id(MyBatis-Plus 实际会回填,Mock 不会)
        doAnswer(invocation -> {
            Cart c = invocation.getArgument(0);
            c.setId(8888L);
            return 1;
        }).when(cartMapper).insert(any(Cart.class));

        // when
        Long cartId = cartService.add(userId, dto);

        // then:返回回填后的 id,且插入的 Cart 字段正确
        assertEquals(8888L, cartId);

        ArgumentCaptor<Cart> captor = ArgumentCaptor.forClass(Cart.class);
        verify(cartMapper).insert(captor.capture());
        Cart inserted = captor.getValue();
        assertEquals(userId, inserted.getUserId());
        assertEquals(skuId, inserted.getSkuId());
        assertEquals(2, inserted.getQuantity());
        assertEquals(1, inserted.getSelected());
        // 不应触发更新
        verify(cartMapper, never()).updateById(any(Cart.class));
    }

    @Test
    @DisplayName("add:已存在 SKU,累加数量并返回原购物车 ID")
    void add_已存在SKU_累加数量返回原ID() {
        // given
        Long userId = 1001L;
        Long skuId = 2002L;
        CartAddDTO dto = new CartAddDTO();
        dto.setSkuId(skuId);
        dto.setQuantity(2);

        when(productFeignClient.getSkuRealtime(skuId)).thenReturn(Result.success(buildSku(skuId, 1, 10)));

        Cart exist = new Cart();
        exist.setId(5555L);
        exist.setUserId(userId);
        exist.setSkuId(skuId);
        exist.setQuantity(1);
        exist.setSelected(1);
        when(cartMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(exist);

        // when
        Long cartId = cartService.add(userId, dto);

        // then:返回原 id,数量累加为 1 + 2 = 3
        assertEquals(5555L, cartId);

        ArgumentCaptor<Cart> captor = ArgumentCaptor.forClass(Cart.class);
        verify(cartMapper).updateById(captor.capture());
        Cart updated = captor.getValue();
        assertEquals(5555L, updated.getId());
        assertEquals(3, updated.getQuantity());
        // 不应触发插入
        verify(cartMapper, never()).insert(any(Cart.class));
    }

    @Test
    @DisplayName("add:商品已下架,抛出 PRODUCT_OFF_SHELF")
    void add_商品已下架_抛异常() {
        // given
        Long userId = 1001L;
        Long skuId = 2003L;
        CartAddDTO dto = new CartAddDTO();
        dto.setSkuId(skuId);
        dto.setQuantity(1);

        when(productFeignClient.getSkuRealtime(skuId)).thenReturn(Result.success(buildSku(skuId, 2, 10)));

        // when & then
        BizException ex = assertThrows(BizException.class, () -> cartService.add(userId, dto));
        assertEquals(ResultCode.PRODUCT_OFF_SHELF.getCode(), ex.getCode());
        verify(cartMapper, never()).insert(any(Cart.class));
        verify(cartMapper, never()).updateById(any(Cart.class));
    }

    @Test
    @DisplayName("add:库存不足(单次购买即超库存),抛出 STOCK_INSUFFICIENT")
    void add_库存不足_抛异常() {
        // given
        Long userId = 1001L;
        Long skuId = 2004L;
        CartAddDTO dto = new CartAddDTO();
        dto.setSkuId(skuId);
        dto.setQuantity(5); // 库存仅 2

        when(productFeignClient.getSkuRealtime(skuId)).thenReturn(Result.success(buildSku(skuId, 1, 2)));

        // when & then
        BizException ex = assertThrows(BizException.class, () -> cartService.add(userId, dto));
        assertEquals(ResultCode.STOCK_INSUFFICIENT.getCode(), ex.getCode());
        verify(cartMapper, never()).insert(any(Cart.class));
        verify(cartMapper, never()).updateById(any(Cart.class));
    }

    @Test
    @DisplayName("add:累加后数量超过库存,抛出 STOCK_INSUFFICIENT")
    void add_累加后超库存_抛异常() {
        // given
        Long userId = 1001L;
        Long skuId = 2005L;
        CartAddDTO dto = new CartAddDTO();
        dto.setSkuId(skuId);
        dto.setQuantity(3); // 已有 5,累加后 8 > 库存 7

        when(productFeignClient.getSkuRealtime(skuId)).thenReturn(Result.success(buildSku(skuId, 1, 7)));

        Cart exist = new Cart();
        exist.setId(6666L);
        exist.setUserId(userId);
        exist.setSkuId(skuId);
        exist.setQuantity(5);
        exist.setSelected(1);
        when(cartMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(exist);

        // when & then
        BizException ex = assertThrows(BizException.class, () -> cartService.add(userId, dto));
        assertEquals(ResultCode.STOCK_INSUFFICIENT.getCode(), ex.getCode());
        // 超库存时不应更新
        verify(cartMapper, never()).updateById(any(Cart.class));
        verify(cartMapper, never()).insert(any(Cart.class));
    }

    // ============ 辅助方法 ============

    private SkuRealtimeVO buildSku(Long skuId, int status, int stock) {
        SkuRealtimeVO sku = new SkuRealtimeVO();
        sku.setSkuId(skuId);
        sku.setSpuId(9001L);
        sku.setSpuName("测试商品");
        sku.setSkuSpec("默认规格");
        sku.setSkuImage("http://img/test.png");
        sku.setPrice(100);
        sku.setStock(stock);
        sku.setStatus(status);
        return sku;
    }
}
