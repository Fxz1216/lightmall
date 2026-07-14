package com.lightmall.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lightmall.common.exception.BizException;
import com.lightmall.common.util.PasswordUtils;
import com.lightmall.user.mapper.PointsLogMapper;
import com.lightmall.user.mapper.UserMapper;
import com.lightmall.user.model.dto.RegisterDTO;
import com.lightmall.user.model.entity.PointsLog;
import com.lightmall.user.model.entity.User;
import com.lightmall.user.service.SmsCodeService;
import com.lightmall.user.service.UserRegisterService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * 用户注册服务实现
 *
 * <p>流程: 校验验证码 → 校验手机号唯一 → BCrypt 加密密码 → 入库 → 初始化积分</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserRegisterServiceImpl implements UserRegisterService {

    private final UserMapper userMapper;
    private final PointsLogMapper pointsLogMapper;
    private final SmsCodeService smsCodeService;

    @Value("${lightmall.user.register.init-points:100}")
    private Integer initPoints;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long register(RegisterDTO dto) {
        // 1. 校验验证码
        smsCodeService.verify(dto.getPhone(), "REGISTER", dto.getSmsCode());

        // 2. 校验手机号唯一
        Long existCount = userMapper.selectCount(
                new LambdaQueryWrapper<User>().eq(User::getPhone, dto.getPhone()));
        if (existCount > 0) {
            throw new BizException(1003, "该手机号已注册");
        }

        // 3. 构建用户实体
        User user = new User();
        user.setPhone(dto.getPhone());
        user.setPhoneMasked(maskPhone(dto.getPhone()));
        user.setPassword(PasswordUtils.encode(dto.getPassword()));
        user.setNickname(dto.getNickname());
        user.setAvatar("https://placeholder.co/200x200?text=" + dto.getNickname());
        user.setGender(0);
        user.setStatus(1);
        user.setLevel(0);
        user.setPoints(initPoints);
        user.setGrowthValue(0);
        userMapper.insert(user);

        // 4. 初始化积分流水
        PointsLog pointsLog = new PointsLog();
        pointsLog.setUserId(user.getId());
        pointsLog.setChangeType(5);
        pointsLog.setAmount(initPoints);
        pointsLog.setBalance(initPoints);
        pointsLog.setBizId("REGISTER:" + user.getId());
        pointsLog.setRemark("新用户注册赠送");
        pointsLog.setCreateTime(LocalDateTime.now());
        pointsLogMapper.insert(pointsLog);

        log.info("[REGISTER] 新用户注册成功 userId={} phone={}", user.getId(), dto.getPhone());
        return user.getId();
    }

    /** 手机号脱敏: 13800138000 → 138****8000 */
    private String maskPhone(String phone) {
        if (phone == null || phone.length() < 11) return phone;
        return phone.substring(0, 3) + "****" + phone.substring(7);
    }
}
