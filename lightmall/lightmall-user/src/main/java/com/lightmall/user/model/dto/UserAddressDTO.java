package com.lightmall.user.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 收货地址新增/修改请求 DTO - 对应接口文档 2.9
 */
@Data
public class UserAddressDTO {

    @NotBlank(message = "收货人不能为空")
    @Size(max = 30, message = "收货人姓名最长30字符")
    private String receiverName;

    @NotBlank(message = "收货人电话不能为空")
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String receiverPhone;

    @NotBlank(message = "省份不能为空")
    private String province;

    @NotBlank(message = "城市不能为空")
    private String city;

    @NotBlank(message = "区/县不能为空")
    private String district;

    @NotBlank(message = "详细地址不能为空")
    @Size(max = 200, message = "详细地址最长200字符")
    private String detailAddress;

    @Pattern(regexp = "^\\d{6}$", message = "邮编为6位数字")
    private String postalCode;

    private Boolean isDefault;
}
