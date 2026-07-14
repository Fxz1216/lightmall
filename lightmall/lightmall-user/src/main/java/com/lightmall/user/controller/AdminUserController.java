package com.lightmall.user.controller;

import com.lightmall.common.result.PageResult;
import com.lightmall.common.result.Result;
import com.lightmall.user.model.dto.StatusDTO;
import com.lightmall.user.model.vo.UserAdminVO;
import com.lightmall.user.service.AdminUserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端用户管理接口
 *
 * <p>用户分页列表 / 状态切换。查询的是 user 表(普通用户)。</p>
 */
@Slf4j
@RestController
@RequestMapping("/admin/users")
@RequiredArgsConstructor
public class AdminUserController {

    private final AdminUserService adminUserService;

    /** 用户分页列表 */
    @GetMapping
    public Result<PageResult<UserAdminVO>> list(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size) {
        return Result.success(adminUserService.pageList(page, size));
    }

    /** 切换用户状态(1-启用 0-禁用) */
    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @Valid @RequestBody StatusDTO dto) {
        adminUserService.updateStatus(id, dto.getStatus());
        return Result.success();
    }
}
