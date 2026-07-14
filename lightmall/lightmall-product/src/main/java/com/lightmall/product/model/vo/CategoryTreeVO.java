package com.lightmall.product.model.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 分类树节点 VO
 *
 * <p>对应接口:GET /category-tree,支持三级嵌套。</p>
 */
@Data
public class CategoryTreeVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 分类 ID */
    private Long id;

    /** 分类名称 */
    private String name;

    /** 图标 URL */
    private String icon;

    /** 子分类列表 */
    private List<CategoryTreeVO> children;
}
