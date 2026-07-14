package com.lightmall.user.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 收货地址响应 VO - 对应接口文档 2.9
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserAddressVO {

    private Long id;

    private String receiverName;

    private String receiverPhone;

    private String province;

    private String city;

    private String district;

    private String detailAddress;

    private String postalCode;

    private Integer isDefault;

    /** 完整地址拼接: 湖北省武汉市洪山区珞喻路1037号 */
    private String fullAddress;
}
