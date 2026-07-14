package com.lightmall.product.model.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 规格属性 VO
 */
@Data
public class SpecVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 规格名称(如「颜色」「尺码」) */
    private String name;

    /** 规格可选值列表 */
    private List<String> values;
}
