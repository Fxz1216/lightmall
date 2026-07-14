package com.lightmall.user.service;

import com.lightmall.user.model.dto.RoleSaveDTO;
import com.lightmall.user.model.vo.RoleVO;

import java.util.List;

/**
 * 管理端角色服务
 */
public interface RoleService {

    /** 角色列表(不分页) */
    List<RoleVO> list();

    /** 创建角色 */
    void create(RoleSaveDTO dto);

    /** 更新角色 */
    void update(Long id, RoleSaveDTO dto);

    /** 删除角色(同时删除 role_permission 关联) */
    void delete(Long id);

    /** 查询角色已分配的权限 ID 列表 */
    List<Long> getRolePermissionIds(Long roleId);

    /** 更新角色权限(先删后插) */
    void updateRolePermissions(Long roleId, List<Long> permissionIds);
}
