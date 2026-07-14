package com.lightmall.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lightmall.common.exception.BizException;
import com.lightmall.common.result.PageResult;
import com.lightmall.common.result.ResultCode;
import com.lightmall.user.mapper.UserMapper;
import com.lightmall.user.model.entity.User;
import com.lightmall.user.model.vo.UserAdminVO;
import com.lightmall.user.service.AdminUserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 管理端用户服务实现
 *
 * <p>分页查询 user 表,字段映射到 UserAdminVO;状态切换仅更新 status 字段。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminUserServiceImpl implements AdminUserService {

    private final UserMapper userMapper;

    @Override
    public PageResult<UserAdminVO> pageList(Integer page, Integer size) {
        Page<User> p = new Page<>(page, size);
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<User>()
                .orderByDesc(User::getCreateTime);
        Page<User> result = userMapper.selectPage(p, wrapper);
        List<UserAdminVO> records = result.getRecords().stream()
                .map(this::toVO)
                .collect(Collectors.toList());
        return PageResult.of(result, records);
    }

    @Override
    public void updateStatus(Long id, Integer status) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BizException(ResultCode.USER_NOT_FOUND);
        }
        userMapper.update(null, new LambdaUpdateWrapper<User>()
                .eq(User::getId, id)
                .set(User::getStatus, status));
        log.info("[ADMIN-USER] 切换用户状态 id={} status={}", id, status);
    }

    private UserAdminVO toVO(User user) {
        return UserAdminVO.builder()
                .id(user.getId())
                .nickname(user.getNickname())
                .phone(user.getPhone())
                .email(user.getEmail())
                .level(user.getLevel())
                .status(user.getStatus())
                .createTime(user.getCreateTime())
                .build();
    }
}
