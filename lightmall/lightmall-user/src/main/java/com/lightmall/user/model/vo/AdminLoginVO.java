package com.lightmall.user.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 管理员登录响应 VO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminLoginVO {

    private String accessToken;

    private String refreshToken;

    /** 过期时间(秒) */
    private Long expireIn;

    private AdminUserInfoVO userInfo;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AdminUserInfoVO {
        private Long userId;
        private String username;
        private String realName;
        private String avatar;
    }
}
