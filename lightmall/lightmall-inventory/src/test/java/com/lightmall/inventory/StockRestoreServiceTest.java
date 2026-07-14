package com.lightmall.inventory;

import com.lightmall.common.redis.RedisConstants;
import com.lightmall.common.redis.RedisService;
import com.lightmall.inventory.mapper.SkuMapper;
import com.lightmall.inventory.model.dto.StockRestoreDTO;
import com.lightmall.inventory.service.impl.StockRestoreServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * StockRestoreService 单元测试
 *
 * <p>测试回滚逻辑:
 * <ul>
 *   <li>预扣记录存在:按记录中的 quantity 回滚,验证 INCRBY + delete + DB restoreStock</li>
 *   <li>预扣记录不存在:回退使用入参 quantity</li>
 * </ul>
 * </p>
 */
@DisplayName("库存回滚服务单元测试")
@ExtendWith(MockitoExtension.class)
class StockRestoreServiceTest {

    private static final String RESERVED_STOCK = "lm:inventory:reserved:";

    @Mock
    private RedisService redisService;

    @Mock
    private SkuMapper skuMapper;

    @InjectMocks
    private StockRestoreServiceImpl stockRestoreService;

    @Test
    @DisplayName("预扣记录存在 - 按记录 quantity 回滚")
    void testRestoreWithReservedRecord() {
        Long skuId = 1001L;
        String orderNo = "ORDER20260625001";
        int reservedQty = 3;

        // 预扣记录值: skuId:quantity
        when(redisService.get(RESERVED_STOCK + orderNo))
                .thenReturn(skuId + ":" + reservedQty);
        when(redisService.increment(anyString(), eq((long) reservedQty)))
                .thenReturn(97L);
        when(redisService.delete(RESERVED_STOCK + orderNo)).thenReturn(true);
        when(skuMapper.restoreStock(skuId, reservedQty)).thenReturn(1);

        StockRestoreDTO dto = new StockRestoreDTO();
        dto.setSkuId(skuId);
        dto.setQuantity(reservedQty);
        dto.setOrderNo(orderNo);

        boolean ok = stockRestoreService.restore(dto);

        assertTrue(ok, "回滚应成功");
        // 验证 Redis INCRBY 回滚
        verify(redisService).increment(RedisConstants.PRODUCT_STOCK + skuId, (long) reservedQty);
        // 验证删除预扣记录
        verify(redisService).delete(RESERVED_STOCK + orderNo);
        // 验证 DB 加回
        verify(skuMapper).restoreStock(skuId, reservedQty);
    }

    @Test
    @DisplayName("预扣记录不存在 - 回退使用入参 quantity")
    void testRestoreWithoutReservedRecord() {
        Long skuId = 1002L;
        String orderNo = "ORDER20260625002";
        int inputQty = 2;

        when(redisService.get(RESERVED_STOCK + orderNo)).thenReturn(null);
        when(redisService.increment(anyString(), eq((long) inputQty))).thenReturn(50L);
        when(redisService.delete(RESERVED_STOCK + orderNo)).thenReturn(true);
        when(skuMapper.restoreStock(skuId, inputQty)).thenReturn(1);

        StockRestoreDTO dto = new StockRestoreDTO();
        dto.setSkuId(skuId);
        dto.setQuantity(inputQty);
        dto.setOrderNo(orderNo);

        boolean ok = stockRestoreService.restore(dto);

        assertTrue(ok, "预扣记录缺失时回滚仍应成功");
        verify(redisService).increment(RedisConstants.PRODUCT_STOCK + skuId, (long) inputQty);
        verify(skuMapper).restoreStock(skuId, inputQty);
    }

    @Test
    @DisplayName("预扣记录 skuId 不一致 - 以预扣记录为准")
    void testRestoreSkuIdMismatch() {
        Long inputSkuId = 1001L;
        Long reservedSkuId = 1002L;
        String orderNo = "ORDER20260625003";
        int reservedQty = 1;

        when(redisService.get(RESERVED_STOCK + orderNo))
                .thenReturn(reservedSkuId + ":" + reservedQty);
        when(redisService.increment(anyString(), eq((long) reservedQty))).thenReturn(80L);
        when(redisService.delete(RESERVED_STOCK + orderNo)).thenReturn(true);
        when(skuMapper.restoreStock(reservedSkuId, reservedQty)).thenReturn(1);

        StockRestoreDTO dto = new StockRestoreDTO();
        dto.setSkuId(inputSkuId);
        dto.setQuantity(reservedQty);
        dto.setOrderNo(orderNo);

        boolean ok = stockRestoreService.restore(dto);

        assertTrue(ok, "skuId 不一致时仍应以预扣记录 skuId 回滚成功");
        // 应使用预扣记录中的 skuId 回滚 DB,而非入参
        verify(skuMapper).restoreStock(reservedSkuId, reservedQty);
        verify(redisService).increment(RedisConstants.PRODUCT_STOCK + reservedSkuId, (long) reservedQty);
    }
}
