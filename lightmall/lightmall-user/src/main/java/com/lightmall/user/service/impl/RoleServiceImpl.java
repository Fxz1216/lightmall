package com.lightmall.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lightmall.common.exception.BizException;
import com.lightmall.common.result.ResultCode;
import com.lightmall.user.mapper.RoleMapper;
import com.lightmall.user.mapper.RolePermissionMapper;
import com.lightmall.user.model.dto.RoleSaveDTO;
import com.lightmall.user.model.entity.Role;
import com.lightmall.user.model.entity.RolePermission;
import com.lightmall.user.model.vo.RoleVO;
import com.lightmall.user.service.RoleService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 管理端角色服务实现
 *
 * <p>CRUD + 角色权限分配。删除角色时同步清理 role_permission 关联记录。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RoleServiceImpl implements RoleService {

    private final RoleMapper roleMapper;
    private final RolePermissionMapper rolePermissionMapper;

    @Override
    public List<RoleVO> list() {
        List<Role> roles = roleMapper.selectList(
                new LambdaQueryWrapper<Role>()
                        .orderByAsc(Role::getId));
        return roles.stream().map(this::toVO).collect(Collectors.toList());
    }

    @Override
    public void create(RoleSaveDTO dto) {
        // 校验 code 唯一
        Long count = roleMapper.selectCount(new LambdaQueryWrapper<Role>()
                .eq(Role::getCode, dto.getCode()));
        if (count != null && count > 0) {
            throw new BizException(ResultCode.CONFLICT, "角色编码已存在");
        }
        Role role = new Role();
        role.setName(dto.getName());
        role.setCode(dto.getCode());
        role.setDescription(dto.getDescription());
        role.setStatus(1);
        roleMapper.insert(role);
        log.info("[ADMIN-ROLE] 创建角色 id={} code={}", role.getId(), role.getCode());
    }

    @Override
    public void update(Long id, RoleSaveDTO dto) {
        Role role = roleMapper.selectById(id);
        if (role == null) {
            throw new BizException(ResultCode.NOT_FOUND, "角色不存在");
        }
        // code 若变更,校验唯一
        if (!dto.getCode().equals(role.getCode())) {
            Long count = roleMapper.selectCount(new LambdaQueryWrapper<Role>()
                    .eq(Role::getCode, dto.getCode())
                    .ne(Role::getId, id));
            if (count != null && count > 0) {
                throw new BizException(ResultCode.CONFLICT, "角色编码已存在");
            }
        }
        roleMapper.update(null, new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<Role>()
                .eq(Role::getId, id)
                .set(Role::getName, dto.getName())
                .set(Role::getCode, dto.getCode())
                .set(Role::getDescription, dto.getDescription()));
        log.info("[ADMIN-ROLE] 更新角色 id={}", id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        Role role = roleMapper.selectById(id);
        if (role == null) {
            throw new BizException(ResultCode.NOT_FOUND, "角色不存在");
        }
        // 删除角色权限关联
        rolePermissionMapper.delete(new LambdaQueryWrapper<RolePermission>()
                .eq(RolePermission::getRoleId, id));
        roleMapper.deleteById(id);
        log.info("[ADMIN-ROLE] 删除角色 id={}", id);
    }

    @Override
    public List<Long> getRolePermissionIds(Long roleId) {
        List<RolePermission> list = rolePermissionMapper.selectList(
                new LambdaQueryWrapper<RolePermission>()
                        .eq(RolePermission::getRoleId, roleId));
        return list.stream()
                .map(RolePermission::getPermissionId)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateRolePermissions(Long roleId, List<Long> permissionIds) {
        Role role = roleMapper.selectById(roleId);
        if (role == null) {
            throw new BizException(ResultCode.NOT_FOUND, "角色不存在");
        }
        // 先删除该角色的所有 role_permission 记录
        rolePermissionMapper.delete(new LambdaQueryWrapper<RolePermission>()
                .eq(RolePermission::getRoleId, roleId));
        // 再批量插入新的
        if (!CollectionUtils.isEmpty(permissionIds)) {
            for (Long permissionId : permissionIds) {
                RolePermission rp = new RolePermission();
                rp.setRoleId(roleId);
                rp.setPermissionId(permissionId);
                rolePermissionMapper.insert(rp);
            }
        }
        log.info("[ADMIN-ROLE] 更新角色权限 roleId={} count={}", roleId,
                permissionIds == null ? 0 : permissionIds.size());
    }

    private RoleVO toVO(Role role) {
        return RoleVO.builder()
                .id(role.getId())
                .name(role.getName())
                .code(role.getCode())
                .description(role.getDescription())
                .status(role.getStatus())
                .build();
    }
}
