package com.lightmall.user.model.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 状态切换 DTO(用户状态/商家状态)
 */
@Data
public class StatusDTO {

    @NotNull(message = "状态不能为空")
    private Integer status;
}
