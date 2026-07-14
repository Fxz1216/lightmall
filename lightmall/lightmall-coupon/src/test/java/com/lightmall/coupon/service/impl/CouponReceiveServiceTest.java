package com.lightmall.coupon.service.impl;

import com.lightmall.common.exception.BizException;
import com.lightmall.common.id.SnowflakeIdWorker;
import com.lightmall.common.redis.RedisConstants;
import com.lightmall.common.redis.RedisService;
import com.lightmall.common.result.ResultCode;
import com.lightmall.coupon.constant.CouponConstants;
import com.lightmall.coupon.mapper.CouponTemplateMapper;
import com.lightmall.coupon.mapper.UserCouponMapper;
import com.lightmall.coupon.model.entity.CouponTemplate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 优惠券领取服务单元测试
 *
 * <p>聚焦 Lua 原子扣减脚本三种返回值场景:-2(未预热)/ -1(库存不足)/ 1(扣减成功)。</p>
 */
@ExtendWith(MockitoExtension.class)
class CouponReceiveServiceTest {

    @Mock private CouponTemplateMapper couponTemplateMapper;
    @Mock private UserCouponMapper userCouponMapper;
    @Mock private RedisService redisService;
    @Mock private StringRedisTemplate stringRedisTemplate;
    @Mock private SnowflakeIdWorker snowflakeIdWorker;
    @Mock private RedissonClient redissonClient;
    @Mock private RLock rLock;
    @Mock private DefaultRedisScript<Long> couponDeductScript;

    @InjectMocks
    private CouponReceiveServiceImpl couponReceiveService;

    private static final Long USER_ID = 10001L;
    private static final Long TEMPLATE_ID = 1L;

    @BeforeEach
    void setUp() throws Exception {
        // 公共桩:模板启用且在有效期内
        CouponTemplate template = new CouponTemplate();
        template.setId(TEMPLATE_ID);
        template.setStatus(CouponConstants.TEMPLATE_STATUS_ENABLE);
        template.setPerLimit(1);
        template.setValidDays(7);
        template.setStartTime(LocalDateTime.now().minusDays(1));
        template.setEndTime(LocalDateTime.now().plusDays(1));
        lenient().when(couponTemplateMapper.selectById(TEMPLATE_ID)).thenReturn(template);

        // 公共桩:用户尚未领取
        lenient().when(userCouponMapper.selectCount(any())).thenReturn(0L);

        // 公共桩:Redisson 锁获取成功
        lenient().when(redissonClient.getLock(anyString())).thenReturn(rLock);
        lenient().when(rLock.tryLock(anyLong(), anyLong(), any())).thenReturn(true);
        lenient().when(rLock.isHeldByCurrentThread()).thenReturn(true);
    }

    @Test
    @DisplayName("Lua 返回 -2:库存未预热,抛 COUPON_NOT_AVAILABLE")
    void receive_stockKeyMissing_throws() {
        when(stringRedisTemplate.execute(any(DefaultRedisScript.class), anyList()))
                .thenReturn(CouponConstants.LUA_STOCK_KEY_MISSING);

        BizException ex = assertThrows(BizException.class,
                () -> couponReceiveService.receive(USER_ID, TEMPLATE_ID));
        assertEquals(ResultCode.COUPON_NOT_AVAILABLE.getCode(), ex.getCode());
        // 库存未预热时不应落库
        verify(userCouponMapper, org.mockito.Mockito.never()).insert(any());
    }

    @Test
    @DisplayName("Lua 返回 -1:库存不足,抛 COUPON_NOT_AVAILABLE")
    void receive_stockInsufficient_throws() {
        when(stringRedisTemplate.execute(any(DefaultRedisScript.class), anyList()))
                .thenReturn(CouponConstants.LUA_STOCK_INSUFFICIENT);

        BizException ex = assertThrows(BizException.class,
                () -> couponReceiveService.receive(USER_ID, TEMPLATE_ID));
        assertEquals(ResultCode.COUPON_NOT_AVAILABLE.getCode(), ex.getCode());
        verify(userCouponMapper, org.mockito.Mockito.never()).insert(any());
    }

    @Test
    @DisplayName("Lua 返回 1:扣减成功,落库用户券并回写模板已领数")
    void receive_success_persistAndIncr() {
        when(stringRedisTemplate.execute(any(DefaultRedisScript.class), anyList()))
                .thenReturn(CouponConstants.LUA_STOCK_DEDUCT_SUCCESS);
        when(snowflakeIdWorker.nextIdStr()).thenReturn("1734567890123456789");

        couponReceiveService.receive(USER_ID, TEMPLATE_ID);

        // 验证落库用户券
        verify(userCouponMapper).insert(any());
        // 验证回写模板 used_quantity + 1
        verify(couponTemplateMapper).update(eq(null), any());
        // 验证锁被释放
        verify(rLock).unlock();
    }

    @Test
    @DisplayName("落库失败:回滚 Redis 库存(INCR)")
    void receive_persistFail_rollbackStock() {
        when(stringRedisTemplate.execute(any(DefaultRedisScript.class), anyList()))
                .thenReturn(CouponConstants.LUA_STOCK_DEDUCT_SUCCESS);
        when(snowflakeIdWorker.nextIdStr()).thenReturn("1");
        // 落库抛异常
        when(userCouponMapper.insert(any())).thenThrow(new RuntimeException("DB 故障"));

        String stockKey = RedisConstants.COUPON_STOCK + TEMPLATE_ID;
        assertThrows(BizException.class,
                () -> couponReceiveService.receive(USER_ID, TEMPLATE_ID));

        // 验证已回滚 Redis 库存
        verify(redisService).increment(stockKey);
        // 验证未执行模板已领数回写(insert 已抛异常,update 不应被调用)
        verify(couponTemplateMapper, org.mockito.Mockito.never()).update(any(), any());
    }
}
