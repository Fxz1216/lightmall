package com.lightmall.user.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 用户信息响应 VO - 对应接口文档 2.7
 *
 * <p>注意: phone 字段返回脱敏后的掩码 (如 138****8000)</p>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserInfoVO {

    private Long userId;

    private String nickname;

    private String avatar;

    /** 脱敏手机号: 138****8000 */
    private String phone;

    private String email;

    private Integer gender;

    private Integer level;

    private Integer points;

    private Integer growthValue;

    /** 会员等级名称: 普通/银卡/金卡/钻石 */
    private String levelName;
}
