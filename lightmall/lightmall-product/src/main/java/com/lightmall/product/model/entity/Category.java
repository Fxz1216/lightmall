package com.lightmall.product.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.lightmall.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 商品分类实体
 *
 * <p>对应数据库表 category,支持三级分类树(parent_id=0 为根)。</p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("category")
public class Category extends BaseEntity {

    /** 分类名称 */
    private String name;

    /** 父分类 ID,0 表示根节点 */
    private Long parentId;

    /** 层级:1-一级,2-二级,3-三级 */
    private Integer level;

    /** 排序值,越小越靠前 */
    private Integer sortOrder;

    /** 图标 URL */
    private String icon;

    /** 状态:0-禁用,1-启用 */
    private Integer status;
}
