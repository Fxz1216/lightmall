package com.lightmall.user.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 管理端店铺列表 VO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ShopVO {

    private Long id;

    private String name;

    private String phone;

    /** 店主昵称(关联 user 表 nickname) */
    private String ownerName;

    /** 1-普通 2-优质 3-旗舰 */
    private Integer level;

    private Integer totalSales;

    /** 0-待审核 1-营业中 2-已冻结 */
    private Integer status;
}
