package com.lightmall.product.model.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 商品详情 VO
 *
 * <p>对应接口:GET /product/detail/{spuId},聚合 SPU、品牌、分类、图片、规格、SKU 信息。</p>
 */
@Data
public class SpuDetailVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** SPU ID */
    private Long spuId;

    /** 商品名称 */
    private String name;

    /** 副标题 */
    private String subtitle;

    /** 分类 ID */
    private Long categoryId;

    /** 分类名称 */
    private String categoryName;

    /** 品牌 ID */
    private Long brandId;

    /** 品牌名称 */
    private String brandName;

    /** 主图 URL */
    private String mainImage;

    /** 商品图片列表 */
    private List<String> imageList;

    /** 商品描述 */
    private String description;

    /** 单位 */
    private String unit;

    /** 最低价格(分) */
    private Integer minPrice;

    /** 最高价格(分) */
    private Integer maxPrice;

    /** 总销量 */
    private Integer totalSales;

    /** 评论总数 */
    private Integer totalComment;

    /** 平均评分 */
    private java.math.BigDecimal avgRating;

    /** 标签列表 */
    private List<String> tags;

    /** 规格属性列表 */
    private List<SpecVO> specs;

    /** SKU 列表 */
    private List<SkuVO> skus;
}
