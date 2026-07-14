package com.lightmall.user.controller;

import com.lightmall.common.result.Result;
import com.lightmall.user.model.dto.RolePermissionDTO;
import com.lightmall.user.model.dto.RoleSaveDTO;
import com.lightmall.user.model.vo.RoleVO;
import com.lightmall.user.service.RoleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 管理端角色管理接口(含角色权限分配)
 */
@Slf4j
@RestController
@RequestMapping("/admin/roles")
@RequiredArgsConstructor
public class RoleController {

    private final RoleService roleService;

    /** 角色列表(不分页) */
    @GetMapping
    public Result<List<RoleVO>> list() {
        return Result.success(roleService.list());
    }

    /** 创建角色 */
    @PostMapping
    public Result<Void> create(@Valid @RequestBody RoleSaveDTO dto) {
        roleService.create(dto);
        return Result.success();
    }

    /** 更新角色 */
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody RoleSaveDTO dto) {
        roleService.update(id, dto);
        return Result.success();
    }

    /** 删除角色 */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        roleService.delete(id);
        return Result.success();
    }

    /** 查询角色已分配的权限 ID 列表 */
    @GetMapping("/{id}/permissions")
    public Result<List<Long>> getRolePermissions(@PathVariable Long id) {
        return Result.success(roleService.getRolePermissionIds(id));
    }

    /** 更新角色权限(全量覆盖) */
    @PutMapping("/{id}/permissions")
    public Result<Void> updateRolePermissions(@PathVariable Long id, @RequestBody RolePermissionDTO dto) {
        roleService.updateRolePermissions(id, dto.getPermissionIds());
        return Result.success();
    }
}
