package com.lightmall.user.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;

/**
 * 角色-权限关联实体 - 对应 role_permission 表(联合主键,无审计字段)
 */
@Data
@TableName("role_permission")
public class RolePermission implements Serializable {

    @TableId(type = IdType.INPUT)
    private Long roleId;

    private Long permissionId;
}
