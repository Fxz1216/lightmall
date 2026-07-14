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
 * 规格属性实体
 *
 * <p>对应数据库表 spec_attribute。仅包含 id/spuId/name/valuesJson/createTime,
 * 不含 update_time / is_deleted,故不继承 BaseEntity。</p>
 * <p>values_json 在数据库中为 JSON 类型,此处用 String 存储,如 ["红","蓝"]。</p>
 */
@Data
@TableName("spec_attribute")
public class SpecAttribute implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键 ID */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 所属 SPU ID */
    private Long spuId;

    /** 规格名称(如「颜色」「尺码」) */
    private String name;

    /** 规格可选值(JSON 字符串,如 ["红","蓝"]) */
    private String valuesJson;

    /** 创建时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
