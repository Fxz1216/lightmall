package com.lightmall.product.model.dto;

import com.lightmall.common.result.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 商品搜索参数
 *
 * <p>对应接口:GET /product/search。继承 PageQuery 获取分页字段(page/size)。</p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ProductSearchDTO extends PageQuery {

    /** 搜索关键词(匹配商品名称/副标题) */
    private String keyword;

    /** 分类 ID */
    private Long categoryId;

    /** 品牌 ID */
    private Long brandId;

    /** 最低价格(分) */
    private Integer minPrice;

    /** 最高价格(分) */
    private Integer maxPrice;

    /** 排序方式:sales-销量,price_asc-价格升序,price_desc-价格降序,newest-最新 */
    private String sortBy;
}
