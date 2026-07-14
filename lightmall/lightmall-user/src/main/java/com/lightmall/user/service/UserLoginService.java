package com.lightmall.user.service;

import com.lightmall.user.model.dto.PasswordLoginDTO;
import com.lightmall.user.model.dto.SmsLoginDTO;
import com.lightmall.user.model.vo.LoginVO;

/**
 * 用户登录服务
 */
public interface UserLoginService {

    /**
     * 密码登录
     */
    LoginVO loginByPassword(PasswordLoginDTO dto, String clientIp);

    /**
     * 短信验证码登录
     */
    LoginVO loginBySms(SmsLoginDTO dto, String clientIp);

    /**
     * 刷新 Token
     */
    LoginVO refresh(String refreshToken);

    /**
     * 退出登录
     */
    void logout(String accessToken, Long userId);
}
