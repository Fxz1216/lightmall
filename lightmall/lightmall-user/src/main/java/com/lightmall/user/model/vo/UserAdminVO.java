package com.lightmall.user.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 管理端用户列表 VO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserAdminVO {

    private Long id;

    private String nickname;

    private String phone;

    private String email;

    /** 0-普通 1-银卡 2-金卡 3-钻石 */
    private Integer level;

    /** 1-正常 0-禁用 */
    private Integer status;

    private LocalDateTime createTime;
}
