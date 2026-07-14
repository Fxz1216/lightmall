package com.lightmall.product.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.lightmall.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * Banner 轮播图实体
 *
 * <p>对应数据库表 banner。</p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("banner")
public class Banner extends BaseEntity {

    /** 标题 */
    private String title;

    /** 图片 URL */
    private String imageUrl;

    /** 跳转链接 URL */
    private String linkUrl;

    /** 排序值,越小越靠前 */
    private Integer sortOrder;

    /** 状态:0-禁用,1-启用 */
    private Integer status;
}
