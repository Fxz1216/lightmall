package com.lightmall.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lightmall.user.model.entity.AdminUser;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface AdminUserMapper extends BaseMapper<AdminUser> {
}
