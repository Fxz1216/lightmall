package com.lightmall.product.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lightmall.common.redis.RedisService;
import com.lightmall.common.result.PageResult;
import com.lightmall.product.mapper.SkuMapper;
import com.lightmall.product.mapper.SpuMapper;
import com.lightmall.product.model.entity.Spu;
import com.lightmall.product.model.vo.SpuAdminVO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cache.CacheManager;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link ProductAdminServiceImpl} 单元测试
 *
 * <p>纯 Mockito 单元测试,不启动 Spring 容器,避免依赖 Nacos/MySQL/Redis。
 * 仅覆盖 listAdmin 方法,其余依赖(skuMapper/redisService/cacheManager)以 Mock 注入但不打桩。</p>
 */
@ExtendWith(MockitoExtension.class)
class ProductAdminServiceImplTest {

    @Mock
    private SpuMapper spuMapper;

    @Mock
    private SkuMapper skuMapper;

    @Mock
    private RedisService redisService;

    @Mock
    private CacheManager cacheManager;

    @InjectMocks
    private ProductAdminServiceImpl productAdminService;

    // ============ listAdmin ============

    @Test
    @DisplayName("listAdmin:有 status 和 shopId 过滤,返回匹配商品")
    void listAdmin_有status和shopId过滤_返回匹配商品() {
        // given:两条上架商品,均属于店铺 10
        Spu s1 = buildSpu(1L, "iPhone", 1, 10L, 599900, 799900);
        Spu s2 = buildSpu(2L, "iPad", 1, 10L, 299900, 499900);
        Page<Spu> page = buildPage(List.of(s1, s2), 2L);

        when(spuMapper.selectPage(any(Page.class), any(LambdaQueryWrapper.class))).thenReturn(page);

        // when
        PageResult<SpuAdminVO> result = productAdminService.listAdmin(1, 20, 1, 10L);

        // then
        assertEquals(2, result.getRecords().size());
        assertEquals(2L, result.getTotal());
        SpuAdminVO vo1 = result.getRecords().get(0);
        assertEquals(1L, vo1.getSpuId());
        assertEquals("iPhone", vo1.getName());
        assertEquals(1, vo1.getStatus());
        assertEquals(10L, vo1.getShopId());
        assertEquals(599900, vo1.getMinPrice());
        assertEquals(799900, vo1.getMaxPrice());
        SpuAdminVO vo2 = result.getRecords().get(1);
        assertEquals(2L, vo2.getSpuId());
        assertEquals(10L, vo2.getShopId());
        verify(spuMapper, times(1)).selectPage(any(Page.class), any(LambdaQueryWrapper.class));
    }

    @Test
    @DisplayName("listAdmin:无过滤条件,返回全部商品")
    void listAdmin_无过滤_返回全部商品() {
        // given:不同状态、不同店铺的商品
        Spu s1 = buildSpu(1L, "商品A", 0, 10L, 100, 200);
        Spu s2 = buildSpu(2L, "商品B", 1, 20L, 300, 400);
        Spu s3 = buildSpu(3L, "商品C", 2, 30L, 500, 600);
        Page<Spu> page = buildPage(List.of(s1, s2, s3), 3L);

        when(spuMapper.selectPage(any(Page.class), any(LambdaQueryWrapper.class))).thenReturn(page);

        // when:status 与 shopId 均为 null
        PageResult<SpuAdminVO> result = productAdminService.listAdmin(1, 20, null, null);

        // then:返回全部,字段正确映射
        assertEquals(3, result.getRecords().size());
        assertEquals(3L, result.getTotal());
        assertEquals("商品A", result.getRecords().get(0).getName());
        assertEquals(0, result.getRecords().get(0).getStatus());
        assertEquals(20L, result.getRecords().get(1).getShopId());
        verify(spuMapper, times(1)).selectPage(any(Page.class), any(LambdaQueryWrapper.class));
    }

    @Test
    @DisplayName("listAdmin:空结果,返回空 PageResult")
    void listAdmin_空结果_返回空PageResult() {
        // given
        Page<Spu> page = buildPage(List.of(), 0L);
        when(spuMapper.selectPage(any(Page.class), any(LambdaQueryWrapper.class))).thenReturn(page);

        // when
        PageResult<SpuAdminVO> result = productAdminService.listAdmin(1, 20, 1, 10L);

        // then
        assertTrue(result.getRecords().isEmpty());
        assertEquals(0L, result.getTotal());
        verify(spuMapper, times(1)).selectPage(any(Page.class), any(LambdaQueryWrapper.class));
    }

    // ============ 辅助方法 ============

    private Spu buildSpu(Long id, String name, int status, Long shopId, int minPrice, int maxPrice) {
        Spu spu = new Spu();
        spu.setId(id);
        spu.setName(name);
        spu.setSubtitle(name + "副标题");
        spu.setMainImage("http://img/" + id + ".png");
        spu.setStatus(status);
        spu.setShopId(shopId);
        spu.setMinPrice(minPrice);
        spu.setMaxPrice(maxPrice);
        spu.setTotalSales(100);
        spu.setAvgRating(new BigDecimal("4.5"));
        spu.setCreateTime(LocalDateTime.now());
        return spu;
    }

    private Page<Spu> buildPage(List<Spu> records, long total) {
        Page<Spu> page = new Page<>(1, 20);
        page.setRecords(new ArrayList<>(records));
        page.setTotal(total);
        return page;
    }
}
