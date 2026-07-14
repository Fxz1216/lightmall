package com.lightmall.product.model.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * Banner VO
 */
@Data
public class BannerVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** Banner ID */
    private Long id;

    /** 标题 */
    private String title;

    /** 图片 URL */
    private String imageUrl;

    /** 跳转链接 URL */
    private String linkUrl;

    /** 排序值 */
    private Integer sortOrder;
}
