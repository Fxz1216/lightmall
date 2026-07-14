package com.lightmall.user.service;

import com.lightmall.user.model.dto.UserInfoUpdateDTO;
import com.lightmall.user.model.vo.UserInfoVO;

/**
 * 用户信息服务
 */
public interface UserInfoService {

    /**
     * 获取当前登录用户信息(手机号脱敏)
     *
     * @param userId 用户 ID
     * @return 用户信息 VO
     */
    UserInfoVO getCurrentUserInfo(Long userId);

    /**
     * 更新用户基本信息(仅 nickname / avatar / birthday / gender)
     *
     * @param userId 用户 ID
     * @param dto    更新参数
     */
    void updateUserInfo(Long userId, UserInfoUpdateDTO dto);
}
