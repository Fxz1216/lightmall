package com.lightmall.user.service;

import com.lightmall.user.model.dto.AdminLoginDTO;
import com.lightmall.user.model.vo.AdminLoginVO;

/**
 * 管理员认证服务
 *
 * <p>处理 admin_user 表的登录认证。</p>
 */
public interface AdminAuthService {

    /** 用户名密码登录 */
    AdminLoginVO login(AdminLoginDTO dto, String clientIp);
}
