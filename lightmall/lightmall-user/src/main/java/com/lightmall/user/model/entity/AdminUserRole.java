package com.lightmall.user.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;

/**
 * 管理员-角色关联实体 - 对应 admin_user_role 表(联合主键,无审计字段)
 */
@Data
@TableName("admin_user_role")
public class AdminUserRole implements Serializable {

    @TableId(type = IdType.INPUT)
    private Long userId;

    private Long roleId;
}
