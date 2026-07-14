package com.lightmall.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.lightmall.common.exception.BizException;
import com.lightmall.user.mapper.UserMapper;
import com.lightmall.user.model.dto.UserInfoUpdateDTO;
import com.lightmall.user.model.entity.User;
import com.lightmall.user.model.vo.UserInfoVO;
import com.lightmall.user.service.UserInfoService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 用户信息服务实现
 *
 * <p>查询返回脱敏后的 UserInfoVO(手机号使用 user.phoneMasked 字段);
 * 更新仅支持 nickname / avatar / birthday / gender 四个字段。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserInfoServiceImpl implements UserInfoService {

    private final UserMapper userMapper;

    /** 会员等级名称: 0-普通 / 1-银卡 / 2-金卡 / 3-钻石 */
    private static final String[] LEVEL_NAMES = {"普通", "银卡", "金卡", "钻石"};

    @Override
    public UserInfoVO getCurrentUserInfo(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(1004, "用户不存在");
        }
        return buildUserInfoVO(user);
    }

    @Override
    public void updateUserInfo(Long userId, UserInfoUpdateDTO dto) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(1004, "用户不存在");
        }
        // 仅更新 nickname/avatar/birthday/gender,非空字段才更新
        LambdaUpdateWrapper<User> wrapper = new LambdaUpdateWrapper<User>()
                .eq(User::getId, userId)
                .set(dto.getNickname() != null, User::getNickname, dto.getNickname())
                .set(dto.getAvatar() != null, User::getAvatar, dto.getAvatar())
                .set(dto.getBirthday() != null, User::getBirthday, dto.getBirthday())
                .set(dto.getGender() != null, User::getGender, dto.getGender());
        userMapper.update(null, wrapper);
        log.info("[USER-INFO] 更新用户信息 userId={}", userId);
    }

    /** 构建 UserInfoVO(手机号脱敏,填充等级名称) */
    private UserInfoVO buildUserInfoVO(User user) {
        int level = user.getLevel() == null ? 0 : user.getLevel();
        String levelName = (level >= 0 && level < LEVEL_NAMES.length) ? LEVEL_NAMES[level] : "普通";
        return UserInfoVO.builder()
                .userId(user.getId())
                .nickname(user.getNickname())
                .avatar(user.getAvatar())
                .phone(user.getPhoneMasked())
                .email(user.getEmail())
                .gender(user.getGender())
                .level(level)
                .points(user.getPoints())
                .growthValue(user.getGrowthValue())
                .levelName(levelName)
                .build();
    }
}
