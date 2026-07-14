package com.lightmall.user.service;

import com.lightmall.user.model.vo.PermissionVO;

import java.util.List;

/**
 * 管理端权限服务
 */
public interface PermissionService {

    /** 权限列表(不分页,平铺返回,前端自行构建树) */
    List<PermissionVO> list();
}
