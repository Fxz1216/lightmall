package com.lightmall.product.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.lightmall.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 品牌实体
 *
 * <p>对应数据库表 brand。</p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("brand")
public class Brand extends BaseEntity {

    /** 品牌名称 */
    private String name;

    /** 品牌 Logo URL */
    private String logo;

    /** 首字母(用于字母索引) */
    private String firstLetter;

    /** 状态:0-禁用,1-启用 */
    private Integer status;
}
