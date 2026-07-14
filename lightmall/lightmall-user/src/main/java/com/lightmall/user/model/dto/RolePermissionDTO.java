package com.lightmall.user.model.dto;

import lombok.Data;

import java.util.List;

/**
 * 角色权限分配 DTO
 */
@Data
public class RolePermissionDTO {

    /** 权限 ID 列表(半选父节点与全选叶子节点的并集,全量存储) */
    private List<Long> permissionIds;
}
