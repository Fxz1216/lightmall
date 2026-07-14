package com.lightmall.user.controller;

import com.lightmall.common.result.Result;
import com.lightmall.user.model.vo.PermissionVO;
import com.lightmall.user.service.PermissionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 管理端权限管理接口
 *
 * <p>平铺返回全部权限,前端自行构建树结构。</p>
 */
@Slf4j
@RestController
@RequestMapping("/admin/permissions")
@RequiredArgsConstructor
public class PermissionController {

    private final PermissionService permissionService;

    /** 权限列表(不分页,平铺) */
    @GetMapping
    public Result<List<PermissionVO>> list() {
        return Result.success(permissionService.list());
    }
}
