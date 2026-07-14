package com.lightmall.user.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.lightmall.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 店铺实体 - 对应 shop 表
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("shop")
public class Shop extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    private String logo;

    private Long ownerId;

    private String phone;

    private String description;

    /** 0-关闭 1-营业 2-违规冻结 */
    private Integer status;

    /** 1-普通 2-优质 3-旗舰 */
    private Integer level;

    private Integer totalSales;
}
