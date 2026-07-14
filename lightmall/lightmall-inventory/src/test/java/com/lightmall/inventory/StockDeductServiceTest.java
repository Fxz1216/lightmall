package com.lightmall.inventory;

import com.lightmall.common.exception.BizException;
import com.lightmall.inventory.model.dto.StockDeductDTO;
import com.lightmall.inventory.service.impl.StockDeductServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * StockDeductService 单元测试
 *
 * <p>测试 Lua 脚本返回 -2(未预热)/ -1(库存不足)/ 1(成功) 三种场景。</p>
 */
@DisplayName("库存预扣服务单元测试")
@ExtendWith(MockitoExtension.class)
class StockDeductServiceTest {

    @Mock
    private StringRedisTemplate stringRedisTemplate;

    @Mock
    private DefaultRedisScript<Long> stockDeductScript;

    @InjectMocks
    private StockDeductServiceImpl stockDeductService;

    @Test
    @DisplayName("Lua 返回 1 - 预扣成功返回 true")
    void testDeductSuccess() {
        when(stringRedisTemplate.execute(
                any(DefaultRedisScript.class),
                anyList(),
                any(Object[].class)))
                .thenReturn(1L);

        StockDeductDTO dto = buildDto(1001L, 2, "ORDER20260625001");
        boolean ok = stockDeductService.deduct(dto);

        assertTrue(ok, "Lua 返回 1 应预扣成功");
        verify(stringRedisTemplate, times(1)).execute(
                any(DefaultRedisScript.class), anyList(), any(Object[].class));
    }

    @Test
    @DisplayName("Lua 返回 -1 - 库存不足抛 1001")
    void testDeductInsufficientStock() {
        when(stringRedisTemplate.execute(
                any(DefaultRedisScript.class),
                anyList(),
                any(Object[].class)))
                .thenReturn(-1L);

        StockDeductDTO dto = buildDto(1001L, 5, "ORDER20260625002");
        BizException ex = assertThrows(BizException.class,
                () -> stockDeductService.deduct(dto));
        assertEquals(1001, ex.getCode(), "应抛 1001 库存不足");
    }

    @Test
    @DisplayName("Lua 返回 -2 - 库存未预热抛异常")
    void testDeductNotPreheated() {
        when(stringRedisTemplate.execute(
                any(DefaultRedisScript.class),
                anyList(),
                any(Object[].class)))
                .thenReturn(-2L);

        StockDeductDTO dto = buildDto(1001L, 1, "ORDER20260625003");
        BizException ex = assertThrows(BizException.class,
                () -> stockDeductService.deduct(dto));
        assertEquals(1001, ex.getCode(), "库存未预热应抛业务异常");
        assertTrue(ex.getMessage().contains("未预热"), "异常信息应包含未预热");
    }

    private StockDeductDTO buildDto(Long skuId, Integer quantity, String orderNo) {
        StockDeductDTO dto = new StockDeductDTO();
        dto.setSkuId(skuId);
        dto.setQuantity(quantity);
        dto.setOrderNo(orderNo);
        return dto;
    }
}
