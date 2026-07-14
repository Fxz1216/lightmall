package com.lightmall.user.model.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

/**
 * 更新用户信息请求 DTO - 对应接口文档 2.8
 */
@Data
public class UserInfoUpdateDTO {

    @Size(max = 30, message = "昵称最长30个字符")
    private String nickname;

    @Size(max = 500, message = "头像URL过长")
    private String avatar;

    private LocalDate birthday;

    private Integer gender;
}
