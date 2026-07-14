package com.lightmall.user.service;

import com.lightmall.user.model.dto.RegisterDTO;

/**
 * 用户注册服务
 */
public interface UserRegisterService {

    /**
     * 注册新用户
     *
     * @param dto 注册信息
     * @return 用户ID
     */
    Long register(RegisterDTO dto);
}
