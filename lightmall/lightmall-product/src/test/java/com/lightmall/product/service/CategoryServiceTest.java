package com.lightmall.product.service;

import com.lightmall.common.redis.RedisConstants;
import com.lightmall.common.redis.RedisService;
import com.lightmall.common.util.JsonUtils;
import com.lightmall.product.mapper.CategoryMapper;
import com.lightmall.product.model.entity.Category;
import com.lightmall.product.model.vo.CategoryTreeVO;
import com.lightmall.product.service.impl.CategoryServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 分类服务单元测试
 *
 * <p>Mock CategoryMapper 与 RedisService,验证三级树构建逻辑与缓存命中/未命中分支。</p>
 */
@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock
    private CategoryMapper categoryMapper;

    @Mock
    private RedisService redisService;

    @InjectMocks
    private CategoryServiceImpl categoryService;

    /** 构造测试分类数据:2 个一级,2 个二级(属一级 1),1 个三级(属二级 11) */
    private List<Category> mockCategories() {
        return List.of(
                cat(1L, "数码", 0L, 1, 1),
                cat(2L, "服饰", 0L, 1, 2),
                cat(11L, "手机", 1L, 2, 1),
                cat(12L, "电脑", 1L, 2, 2),
                cat(111L, "智能手机", 11L, 3, 1)
        );
    }

    private Category cat(long id, String name, long parentId, int level, int sortOrder) {
        Category c = new Category();
        c.setId(id);
        c.setName(name);
        c.setParentId(parentId);
        c.setLevel(level);
        c.setSortOrder(sortOrder);
        c.setStatus(1);
        return c;
    }

    @Test
    void getCategoryTree_缓存未命中_回源DB并构建三级树() {
        // given:Redis 未命中
        when(redisService.get(RedisConstants.CATEGORY_TREE)).thenReturn(null);
        when(categoryMapper.selectList(any())).thenReturn(mockCategories());

        // when
        List<CategoryTreeVO> tree = categoryService.getCategoryTree();

        // then:验证树结构
        assertNotNull(tree);
        assertEquals(2, tree.size(), "应有 2 个一级分类");

        CategoryTreeVO digital = tree.get(0);
        assertEquals(1L, digital.getId());
        assertEquals("数码", digital.getName());
        assertEquals(2, digital.getChildren().size(), "数码下应有 2 个二级分类");

        CategoryTreeVO phone = digital.getChildren().get(0);
        assertEquals(11L, phone.getId());
        assertEquals("手机", phone.getName());
        assertEquals(1, phone.getChildren().size(), "手机下应有 1 个三级分类");
        assertEquals("智能手机", phone.getChildren().get(0).getName());

        // 电脑下无三级分类
        CategoryTreeVO computer = digital.getChildren().get(1);
        assertEquals(0, computer.getChildren().size());

        // 服饰下无二级分类
        assertEquals(0, tree.get(1).getChildren().size());

        // 验证写回 Redis(30min TTL)
        verify(redisService).set(eq(RedisConstants.CATEGORY_TREE), anyString(),
                eq(RedisConstants.TTL_CATEGORY_TREE), any());
    }

    @Test
    void getCategoryTree_缓存命中_直接返回不查DB() {
        // given:Redis 命中,返回预先序列化的树
        List<CategoryTreeVO> cached = List.of(
                buildVO(1L, "数码", List.of(buildVO(11L, "手机", null)))
        );
        String json = JsonUtils.toJson(cached);
        when(redisService.get(RedisConstants.CATEGORY_TREE)).thenReturn(json);

        // when
        List<CategoryTreeVO> tree = categoryService.getCategoryTree();

        // then
        assertNotNull(tree);
        assertEquals(1, tree.size());
        assertEquals("数码", tree.get(0).getName());
        assertEquals("手机", tree.get(0).getChildren().get(0).getName());

        // 未查 DB
        verify(categoryMapper, never()).selectList(any());
        // 未写回 Redis
        verify(redisService, never()).set(anyString(), anyString(), anyLong(), any());
    }

    @Test
    void getCategoryTree_解析缓存JSON_类型正确() {
        // given:构造含三级的缓存 JSON,验证 TypeReference 反序列化正确
        List<CategoryTreeVO> cached = List.of(
                buildVO(1L, "数码", List.of(
                        buildVO(11L, "手机", List.of(buildVO(111L, "智能手机", null)))
                ))
        );
        when(redisService.get(RedisConstants.CATEGORY_TREE)).thenReturn(JsonUtils.toJson(cached));

        // when
        List<CategoryTreeVO> tree = categoryService.getCategoryTree();

        // then:三级嵌套正确
        assertEquals(111L, tree.get(0).getChildren().get(0).getChildren().get(0).getId());
    }

    private CategoryTreeVO buildVO(long id, String name, List<CategoryTreeVO> children) {
        CategoryTreeVO vo = new CategoryTreeVO();
        vo.setId(id);
        vo.setName(name);
        vo.setChildren(children);
        return vo;
    }
}
