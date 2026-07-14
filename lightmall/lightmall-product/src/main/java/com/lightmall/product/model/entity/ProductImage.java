package com.lightmall.product.model.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 商品图片实体
 *
 * <p>对应数据库表 product_image。仅包含 id/spuId/imageUrl/sortOrder/isMain/createTime,
 * 不含 update_time / is_deleted,故不继承 BaseEntity。</p>
 */
@Data
@TableName("product_image")
public class ProductImage implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键 ID */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 所属 SPU ID */
    private Long spuId;

    /** 图片 URL */
    private String imageUrl;

    /** 排序值,越小越靠前 */
    private Integer sortOrder;

    /** 是否主图:0-否,1-是 */
    private Integer isMain;

    /** 创建时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
