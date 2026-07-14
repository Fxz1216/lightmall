package com.lightmall.product.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.lightmall.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * SPU 实体(商品主表)
 *
 * <p>对应数据库表 spu。image_list 字段在数据库中为 JSON 类型,此处用 String 存储 JSON 字符串。</p>
 * <p>价格字段单位均为「分」(整数),避免浮点精度问题。</p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("spu")
public class Spu extends BaseEntity {

    /** 商品名称 */
    private String name;

    /** 副标题 */
    private String subtitle;

    /** 所属分类 ID(三级分类) */
    private Long categoryId;

    /** 品牌 ID */
    private Long brandId;

    /** 店铺 ID */
    private Long shopId;

    /** 主图 URL */
    private String mainImage;

    /** 商品图片列表(JSON 字符串,如 ["url1","url2"]) */
    private String imageList;

    /** 商品描述(富文本) */
    private String description;

    /** 单位(件/箱/盒等) */
    private String unit;

    /** 状态:0-草稿,1-上架,2-下架 */
    private Integer status;

    /** 最低价格(分) */
    private Integer minPrice;

    /** 最高价格(分) */
    private Integer maxPrice;

    /** 总销量 */
    private Integer totalSales;

    /** 评论总数 */
    private Integer totalComment;

    /** 平均评分(DECIMAL(2,1)) */
    private BigDecimal avgRating;

    /** 标签(逗号分隔字符串,如 "新品,热销") */
    private String tags;
}
