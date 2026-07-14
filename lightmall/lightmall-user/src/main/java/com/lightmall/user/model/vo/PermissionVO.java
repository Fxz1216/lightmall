package com.lightmall.user.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 权限列表 VO(平铺,前端自行构建树)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PermissionVO {

    private Long id;

    private String name;

    private String code;

    /** 1-菜单 2-按钮 3-接口 */
    private Integer type;

    private String url;

    private Long parentId;

    private Integer sortOrder;
}
