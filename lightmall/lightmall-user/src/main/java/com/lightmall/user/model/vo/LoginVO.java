package com.lightmall.user.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 登录响应 VO - 对应接口文档 2.3/2.4 响应
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoginVO {

    private String accessToken;

    private String refreshToken;

    /** 过期时间(秒) */
    private Long expireIn;

    private UserInfoVO userInfo;
}
