package com.lightmall.user.service;

import com.lightmall.common.result.PageResult;
import com.lightmall.user.model.vo.UserAdminVO;

/**
 * 管理端用户服务
 *
 * <p>注意:此处查询的是 user 表(普通用户),不是 admin_user 表。</p>
 */
public interface AdminUserService {

    /** 用户分页列表 */
    PageResult<UserAdminVO> pageList(Integer page, Integer size);

    /** 切换用户状态(1-启用 0-禁用) */
    void updateStatus(Long id, Integer status);
}
