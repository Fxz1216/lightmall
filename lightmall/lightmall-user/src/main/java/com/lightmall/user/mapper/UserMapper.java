package com.lightmall.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lightmall.user.model.entity.User;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface UserMapper extends BaseMapper<User> {
}
