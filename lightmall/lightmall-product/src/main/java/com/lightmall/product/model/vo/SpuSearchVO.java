package com.lightmall.product.model.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 商品搜索结果 VO
 *
 * <p>对应接口:GET /product/search 的列表项。</p>
 */
@Data
public class SpuSearchVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** SPU ID */
    private Long spuId;

    /** 商品名称 */
    private String name;

    /** 副标题 */
    private String subtitle;

    /** 主图 URL */
    private String mainImage;

    /** 最低价格(分) */
    private Integer minPrice;

    /** 最高价格(分) */
    private Integer maxPrice;

    /** 总销量 */
    private Integer totalSales;

    /** 平均评分 */
    private BigDecimal avgRating;

    /** 标签列表(由逗号分隔字符串转换而来) */
    private List<String> tags;
}
