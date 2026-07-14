package com.lightmall.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lightmall.user.mapper.PermissionMapper;
import com.lightmall.user.model.entity.Permission;
import com.lightmall.user.model.vo.PermissionVO;
import com.lightmall.user.service.PermissionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 管理端权限服务实现
 *
 * <p>平铺返回全部权限,按 sortOrder 升序、id 升序排列,前端自行构建树结构。</p>
 */
@Service
@RequiredArgsConstructor
public class PermissionServiceImpl implements PermissionService {

    private final PermissionMapper permissionMapper;

    @Override
    public List<PermissionVO> list() {
        List<Permission> list = permissionMapper.selectList(
                new LambdaQueryWrapper<Permission>()
                        .orderByAsc(Permission::getSortOrder)
                        .orderByAsc(Permission::getId));
        return list.stream().map(this::toVO).collect(Collectors.toList());
    }

    private PermissionVO toVO(Permission p) {
        return PermissionVO.builder()
                .id(p.getId())
                .name(p.getName())
                .code(p.getCode())
                .type(p.getType())
                .url(p.getUrl())
                .parentId(p.getParentId())
                .sortOrder(p.getSortOrder())
                .build();
    }
}
