package com.lightmall.user.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * 发送验证码请求 DTO - 对应接口文档 2.2
 */
@Data
public class SmsCodeDTO {

    @NotBlank(message = "手机号不能为空")
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;

    @NotBlank(message = "场景不能为空")
    @Pattern(regexp = "REGISTER|LOGIN|RESET_PWD|BIND", message = "场景值非法")
    private String scene;
}
