package com.lightmall.product.model.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Map;

/**
 * SKU VO(详情页展示)
 */
@Data
public class SkuVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** SKU ID */
    private Long id;

    /** SKU 编码 */
    private String skuCode;

    /** 规格值(由 JSON 字符串转换而来,如 {"颜色":"红","尺码":"L"}) */
    private Map<String, String> specValues;

    /** 售价(分) */
    private Integer price;

    /** 市场价(分) */
    private Integer marketPrice;

    /** 库存数量 */
    private Integer stock;

    /** SKU 图片 URL */
    private String image;

    /** 状态:0-禁用,1-启用 */
    private Integer status;
}
