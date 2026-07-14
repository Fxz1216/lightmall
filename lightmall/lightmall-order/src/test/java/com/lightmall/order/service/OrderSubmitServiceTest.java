package com.lightmall.order.service;

import com.lightmall.common.exception.BizException;
import com.lightmall.common.id.SnowflakeIdWorker;
import com.lightmall.common.redis.RedisService;
import com.lightmall.common.result.Result;
import com.lightmall.order.feign.CouponFeignClient;
import com.lightmall.order.feign.InventoryFeignClient;
import com.lightmall.order.feign.ProductFeignClient;
import com.lightmall.order.feign.vo.SkuRealtimeVO;
import com.lightmall.order.mapper.CartMapper;
import com.lightmall.order.mapper.TOrderItemMapper;
import com.lightmall.order.mapper.TOrderLogMapper;
import com.lightmall.order.mapper.TOrderMapper;
import com.lightmall.order.model.dto.OrderSubmitDTO;
import com.lightmall.order.model.entity.Cart;
import com.lightmall.order.model.entity.TOrder;
import com.lightmall.order.model.vo.OrderSubmitVO;
import com.lightmall.order.service.impl.OrderAsyncHelper;
import com.lightmall.order.service.impl.OrderSubmitServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

/**
 * 订单提交服务单元测试
 *
 * <p>Mock Feign 与 Mapper,验证:
 * <ul>
 *   <li>金额计算:total = Σ(price×qty),pay = total - discount + freight</li>
 *   <li>幂等:相同 cartIds 重复提交返回相同 orderNo</li>
 *   <li>库存预扣失败回滚:抛异常</li>
 * </ul>
 * </p>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class OrderSubmitServiceTest {

    @InjectMocks
    private OrderSubmitServiceImpl orderSubmitService;

    @Mock private CartMapper cartMapper;
    @Mock private TOrderMapper orderMapper;
    @Mock private TOrderItemMapper orderItemMapper;
    @Mock private TOrderLogMapper orderLogMapper;
    @Mock private ProductFeignClient productFeignClient;
    @Mock private CouponFeignClient couponFeignClient;
    @Mock private InventoryFeignClient inventoryFeignClient;
    @Mock private RedisService redisService;
    @Mock private SnowflakeIdWorker snowflakeIdWorker;
    @Mock private OrderAsyncHelper asyncHelper;

    private static final Long USER_ID = 1001L;

    @BeforeEach
    void setUp() {
        // 注入 @Value 字段(纯 Mockito 环境不会自动注入)
        ReflectionTestUtils.setField(orderSubmitService, "closeTimeout", 1800L);
        ReflectionTestUtils.setField(orderSubmitService, "freightAmount", 1000);
        ReflectionTestUtils.setField(orderSubmitService, "idempotentTtl", 1800L);
    }

    /**
     * 金额计算:1 件 SKU 单价 1000 分 × 数量 2 = 2000;无优惠;运费 1000;实付 3000
     */
    @Test
    void testAmountCalculation() {
        // given: 购物车 1 项
        Cart cart = new Cart();
        cart.setId(1L);
        cart.setUserId(USER_ID);
        cart.setSkuId(1001L);
        cart.setQuantity(2);
        cart.setSelected(1);
        when(cartMapper.selectBatchIds(anyList())).thenReturn(List.of(cart));

        // SKU 实时:单价 1000 分,库存 10,上架
        SkuRealtimeVO sku = new SkuRealtimeVO();
        sku.setSkuId(1001L);
        sku.setPrice(1000);
        sku.setStock(10);
        sku.setStatus(1);
        when(productFeignClient.getSkuRealtime(1001L)).thenReturn(Result.success(sku));

        // 幂等 SETNX 成功
        when(redisService.setIfAbsent(anyString(), anyString(), anyLong(), any())).thenReturn(true);
        // 预扣成功
        when(inventoryFeignClient.deduct(any())).thenReturn(Result.success(true));
        // 雪花 ID 固定
        when(snowflakeIdWorker.nextId()).thenReturn(123L);

        OrderSubmitDTO dto = new OrderSubmitDTO();
        dto.setAddressId(10L);
        dto.setCartIds(List.of(1L));

        // when
        OrderSubmitVO vo = orderSubmitService.submit(USER_ID, dto);

        // then: total=2000, discount=0, freight=1000, pay=3000
        assertNotNull(vo.getOrderNo());
        assertEquals(3000, vo.getPayAmount());
        assertNotNull(vo.getExpireTime());
    }

    /**
     * 幂等:相同 cartIds 重复提交,第二次返回相同 orderNo
     */
    @Test
    void testIdempotentReturnSameOrderNo() {
        Cart cart = new Cart();
        cart.setId(1L);
        cart.setUserId(USER_ID);
        cart.setSkuId(1001L);
        cart.setQuantity(2);
        cart.setSelected(1);
        when(cartMapper.selectBatchIds(anyList())).thenReturn(List.of(cart));

        SkuRealtimeVO sku = new SkuRealtimeVO();
        sku.setSkuId(1001L);
        sku.setPrice(1000);
        sku.setStock(10);
        sku.setStatus(1);
        when(productFeignClient.getSkuRealtime(1001L)).thenReturn(Result.success(sku));
        when(inventoryFeignClient.deduct(any())).thenReturn(Result.success(true));
        when(snowflakeIdWorker.nextId()).thenReturn(123L);

        OrderSubmitDTO dto = new OrderSubmitDTO();
        dto.setAddressId(10L);
        dto.setCartIds(List.of(1L));

        // 第一次:SETNX 成功,走完整下单流程
        when(redisService.setIfAbsent(anyString(), anyString(), anyLong(), any())).thenReturn(true);
        OrderSubmitVO v1 = orderSubmitService.submit(USER_ID, dto);
        String orderNo = v1.getOrderNo();

        // 第二次:相同 cartIds,SETNX 失败 → 命中幂等,返回相同 orderNo
        when(redisService.setIfAbsent(anyString(), anyString(), anyLong(), any())).thenReturn(false);
        when(redisService.get(anyString())).thenReturn(orderNo);
        TOrder exist = new TOrder();
        exist.setOrderNo(orderNo);
        exist.setPayAmount(3000);
        exist.setCreateTime(LocalDateTime.now());
        when(orderMapper.selectOne(any())).thenReturn(exist);

        OrderSubmitVO v2 = orderSubmitService.submit(USER_ID, dto);

        // then: 两次返回相同 orderNo 与金额
        assertEquals(orderNo, v2.getOrderNo());
        assertEquals(3000, v2.getPayAmount());
    }

    /**
     * 库存预扣失败:抛业务异常(库存不足)
     */
    @Test
    void testStockDeductFailThrows() {
        Cart cart = new Cart();
        cart.setId(1L);
        cart.setUserId(USER_ID);
        cart.setSkuId(1001L);
        cart.setQuantity(2);
        cart.setSelected(1);
        when(cartMapper.selectBatchIds(anyList())).thenReturn(List.of(cart));

        SkuRealtimeVO sku = new SkuRealtimeVO();
        sku.setSkuId(1001L);
        sku.setPrice(1000);
        sku.setStock(10);
        sku.setStatus(1);
        when(productFeignClient.getSkuRealtime(1001L)).thenReturn(Result.success(sku));
        when(redisService.setIfAbsent(anyString(), anyString(), anyLong(), any())).thenReturn(true);
        when(snowflakeIdWorker.nextId()).thenReturn(123L);
        // 预扣返回 false(库存不足)
        when(inventoryFeignClient.deduct(any())).thenReturn(Result.success(false));

        OrderSubmitDTO dto = new OrderSubmitDTO();
        dto.setAddressId(10L);
        dto.setCartIds(List.of(1L));

        // when / then: 抛业务异常
        assertThrows(BizException.class, () -> orderSubmitService.submit(USER_ID, dto));
    }
}
