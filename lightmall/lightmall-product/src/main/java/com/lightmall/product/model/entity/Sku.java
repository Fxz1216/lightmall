package com.lightmall.product.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.lightmall.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * SKU 实体(库存量单位)
 *
 * <p>对应数据库表 sku。spec_values 字段在数据库中为 JSON 类型,此处用 String 存储 JSON 字符串,
 * 如 {"颜色":"红","尺码":"L"}。</p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sku")
public class Sku extends BaseEntity {

    /** 所属 SPU ID */
    private Long spuId;

    /** SKU 编码(唯一) */
    private String skuCode;

    /** 规格值(JSON 字符串,如 {"颜色":"红","尺码":"L"}) */
    private String specValues;

    /** 售价(分) */
    private Integer price;

    /** 市场价(分) */
    private Integer marketPrice;

    /** 成本价(分) */
    private Integer costPrice;

    /** 库存数量 */
    private Integer stock;

    /** SKU 图片 URL */
    private String image;

    /** 状态:0-禁用,1-启用 */
    private Integer status;
}
