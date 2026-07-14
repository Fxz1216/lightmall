package com.lightmall.user.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 角色新增/修改 DTO
 */
@Data
public class RoleSaveDTO {

    @NotBlank(message = "角色名称不能为空")
    @Size(max = 50, message = "角色名称最长50字符")
    private String name;

    @NotBlank(message = "角色编码不能为空")
    @Size(max = 50, message = "角色编码最长50字符")
    private String code;

    @Size(max = 200, message = "描述最长200字符")
    private String description;
}
