package com.lightmall.product.model.vo;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * B 端商品列表 VO
 *
 * <p>对应接口:GET /admin/product/list。比 C 端 {@link SpuSearchVO} 多 status 与 shopId 字段,
 * 供商家/管理员查看全部状态(草稿/上架/下架)的商品。</p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class SpuAdminVO extends SpuSearchVO {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 商品状态:0-草稿,1-上架,2-下架 */
    private Integer status;

    /** 所属店铺 ID */
    private Long shopId;
}
