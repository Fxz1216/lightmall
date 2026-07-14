package com.lightmall.product.service;

import com.lightmall.common.exception.BizException;
import com.lightmall.common.redis.RedisConstants;
import com.lightmall.common.redis.RedisService;
import com.lightmall.common.util.JsonUtils;
import com.lightmall.product.mapper.BrandMapper;
import com.lightmall.product.mapper.CategoryMapper;
import com.lightmall.product.mapper.ProductImageMapper;
import com.lightmall.product.mapper.SkuMapper;
import com.lightmall.product.mapper.SpecAttributeMapper;
import com.lightmall.product.mapper.SpuMapper;
import com.lightmall.product.model.entity.Brand;
import com.lightmall.product.model.entity.Category;
import com.lightmall.product.model.entity.Sku;
import com.lightmall.product.model.entity.SpecAttribute;
import com.lightmall.product.model.entity.Spu;
import com.lightmall.product.model.vo.SpuDetailVO;
import com.lightmall.product.service.impl.ProductDetailServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 商品详情服务单元测试
 *
 * <p>Mock 全部 Mapper 与 RedisService,验证多级缓存命中/未命中分支。
 * 注意:单元测试中 @Cacheable(Caffeine)不生效,此处聚焦 Redis + DB 两级逻辑。</p>
 */
@ExtendWith(MockitoExtension.class)
class ProductDetailServiceTest {

    private static final Long SPU_ID = 1001L;

    @Mock
    private SpuMapper spuMapper;
    @Mock
    private BrandMapper brandMapper;
    @Mock
    private CategoryMapper categoryMapper;
    @Mock
    private ProductImageMapper productImageMapper;
    @Mock
    private SpecAttributeMapper specAttributeMapper;
    @Mock
    private SkuMapper skuMapper;
    @Mock
    private RedisService redisService;

    @InjectMocks
    private ProductDetailServiceImpl productDetailService;

    @Test
    void getDetail_缓存未命中_回源DB聚合并写回Redis() {
        // given:Redis 未命中
        when(redisService.get(RedisConstants.PRODUCT_INFO + SPU_ID)).thenReturn(null);

        Spu spu = new Spu();
        spu.setId(SPU_ID);
        spu.setName("iPhone 16");
        spu.setSubtitle("苹果新机");
        spu.setCategoryId(11L);
        spu.setBrandId(5L);
        spu.setMainImage("http://img/main.jpg");
        spu.setImageList("[\"http://img/1.jpg\",\"http://img/2.jpg\"]");
        spu.setUnit("件");
        spu.setStatus(1);
        spu.setMinPrice(599900);
        spu.setMaxPrice(799900);
        spu.setTotalSales(1000);
        spu.setTotalComment(200);
        spu.setAvgRating(new BigDecimal("4.5"));
        spu.setTags("新品,热销");
        when(spuMapper.selectById(SPU_ID)).thenReturn(spu);

        Brand brand = new Brand();
        brand.setId(5L);
        brand.setName("Apple");
        when(brandMapper.selectById(5L)).thenReturn(brand);

        Category category = new Category();
        category.setId(11L);
        category.setName("手机");
        when(categoryMapper.selectById(11L)).thenReturn(category);

        // 图片表无数据,验证回退到 SPU 的 image_list JSON 字段解析(应得 2 张图)
        when(productImageMapper.selectList(any())).thenReturn(List.of());

        SpecAttribute spec = new SpecAttribute();
        spec.setId(1L);
        spec.setSpuId(SPU_ID);
        spec.setName("颜色");
        spec.setValuesJson("[\"黑\",\"白\"]");
        when(specAttributeMapper.selectList(any())).thenReturn(List.of(spec));

        Sku sku = new Sku();
        sku.setId(2001L);
        sku.setSpuId(SPU_ID);
        sku.setSkuCode("IP16-BLACK");
        sku.setSpecValues("{\"颜色\":\"黑\"}");
        sku.setPrice(599900);
        sku.setMarketPrice(649900);
        sku.setStock(50);
        sku.setStatus(1);
        when(skuMapper.selectList(any())).thenReturn(List.of(sku));

        // when
        SpuDetailVO vo = productDetailService.getDetail(SPU_ID);

        // then:验证聚合结果
        assertNotNull(vo);
        assertEquals(SPU_ID, vo.getSpuId());
        assertEquals("iPhone 16", vo.getName());
        assertEquals("Apple", vo.getBrandName());
        assertEquals("手机", vo.getCategoryName());
        assertEquals(599900, vo.getMinPrice());
        assertEquals(2, vo.getTags().size(), "tags 应由逗号分隔字符串转为 2 元素列表");
        assertEquals(2, vo.getImageList().size(), "imageList 应解析为 2 张图");
        assertEquals(1, vo.getSpecs().size());
        assertEquals(2, vo.getSpecs().get(0).getValues().size());
        assertEquals(1, vo.getSkus().size());
        assertEquals("黑", vo.getSkus().get(0).getSpecValues().get("颜色"));

        // 验证写回 Redis(10min TTL)
        verify(redisService).set(eq(RedisConstants.PRODUCT_INFO + SPU_ID), anyString(),
                eq(RedisConstants.TTL_PRODUCT_INFO), any());
    }

    @Test
    void getDetail_缓存命中_直接返回不查DB() {
        // given:Redis 命中,返回预先序列化的 VO
        SpuDetailVO cached = new SpuDetailVO();
        cached.setSpuId(SPU_ID);
        cached.setName("iPhone 16");
        cached.setBrandName("Apple");
        cached.setMinPrice(599900);
        when(redisService.get(RedisConstants.PRODUCT_INFO + SPU_ID))
                .thenReturn(JsonUtils.toJson(cached));

        // when
        SpuDetailVO vo = productDetailService.getDetail(SPU_ID);

        // then
        assertNotNull(vo);
        assertEquals(SPU_ID, vo.getSpuId());
        assertEquals("iPhone 16", vo.getName());
        assertEquals("Apple", vo.getBrandName());

        // 未查 DB
        verify(spuMapper, never()).selectById(anyLong());
        verify(brandMapper, never()).selectById(anyLong());
        // 未写回 Redis
        verify(redisService, never()).set(anyString(), anyString(), anyLong(), any());
    }

    @Test
    void getDetail_商品不存在_抛出业务异常() {
        when(redisService.get(RedisConstants.PRODUCT_INFO + SPU_ID)).thenReturn(null);
        when(spuMapper.selectById(SPU_ID)).thenReturn(null);

        assertThrows(BizException.class, () -> productDetailService.getDetail(SPU_ID));

        verify(redisService, never()).set(anyString(), anyString(), anyLong(), any());
    }
}
