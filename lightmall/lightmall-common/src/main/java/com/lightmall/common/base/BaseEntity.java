package com.lightmall.common.base;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 基础实体
 *
 * <p>所有业务表实体继承此类,统一审计字段(create_time/update_time/is_deleted)。</p>
 *
 * <p>MyBatis-Plus 自动填充:create_time 在 insert 时填充,update_time 在 insert/update 时填充。</p>
 */
@Data
public abstract class BaseEntity implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 主键 ID(雪花算法生成,由 Service 显式设置或用 @TableId IdType.ASSIGN_ID) */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 创建时间(自动填充) */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** 更新时间(自动填充) */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    /** 逻辑删除:0-否,1-是 */
    @TableLogic
    @TableField(fill = FieldFill.INSERT)
    private Integer isDeleted;
}
