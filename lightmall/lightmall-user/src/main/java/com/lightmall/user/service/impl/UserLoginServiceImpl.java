package com.lightmall.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.lightmall.common.exception.BizException;
import com.lightmall.common.jwt.JwtUtil;
import com.lightmall.common.redis.RedisConstants;
import com.lightmall.common.redis.RedisService;
import com.lightmall.common.util.PasswordUtils;
import com.lightmall.user.mapper.UserMapper;
import com.lightmall.user.model.dto.PasswordLoginDTO;
import com.lightmall.user.model.dto.SmsLoginDTO;
import com.lightmall.user.model.entity.User;
import com.lightmall.user.model.vo.LoginVO;
import com.lightmall.user.model.vo.UserInfoVO;
import com.lightmall.user.service.SmsCodeService;
import com.lightmall.user.service.UserLoginService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;

/**
 * 用户登录服务实现
 *
 * <p>JWT 双 Token 机制:</p>
 * <ul>
 *   <li>Access Token: 2 小时有效,客户端每次请求携带</li>
 *   <li>Refresh Token: 7 天有效,存入 Redis lm:user:token:{userId},用于刷新 Access Token</li>
 *   <li>退出登录: 将 Access Token 加入黑名单 lm:blacklist:token:{tokenId} 2 小时</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserLoginServiceImpl implements UserLoginService {

    private final UserMapper userMapper;
    private final SmsCodeService smsCodeService;
    private final JwtUtil jwtUtil;
    private final RedisService redisService;

    @Override
    public LoginVO loginByPassword(PasswordLoginDTO dto, String clientIp) {
        // 1. 查询用户
        User user = userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getPhone, dto.getPhone()));
        if (user == null) {
            throw new BizException(1004, "账号不存在");
        }
        // 2. 校验密码
        if (!PasswordUtils.matches(dto.getPassword(), user.getPassword())) {
            throw new BizException(1005, "手机号或密码错误");
        }
        // 3. 校验状态
        if (user.getStatus() == 0) {
            throw new BizException(1006, "账号已被禁用,请联系客服");
        }
        return doLogin(user, clientIp);
    }

    @Override
    public LoginVO loginBySms(SmsLoginDTO dto, String clientIp) {
        // 1. 校验验证码
        smsCodeService.verify(dto.getPhone(), "LOGIN", dto.getSmsCode());

        // 2. 查询用户,不存在则自动注册
        User user = userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getPhone, dto.getPhone()));
        if (user == null) {
            user = new User();
            user.setPhone(dto.getPhone());
            user.setPhoneMasked(maskPhone(dto.getPhone()));
            user.setPassword(PasswordUtils.encode("SMS_AUTO_REGISTER"));
            user.setNickname("用户" + dto.getPhone().substring(7));
            user.setAvatar("https://placeholder.co/200x200?text=U");
            user.setGender(0);
            user.setStatus(1);
            user.setLevel(0);
            user.setPoints(0);
            user.setGrowthValue(0);
            userMapper.insert(user);
            log.info("[LOGIN-SMS] 新用户自动注册 userId={}", user.getId());
        } else if (user.getStatus() == 0) {
            throw new BizException(1006, "账号已被禁用,请联系客服");
        }
        return doLogin(user, clientIp);
    }

    @Override
    public LoginVO refresh(String refreshToken) {
        // 1. 校验 refreshToken
        if (!jwtUtil.validateToken(refreshToken)) {
            throw new BizException(1007, "refreshToken 无效或已过期");
        }
        if (!"REFRESH".equals(jwtUtil.getTokenType(refreshToken))) {
            throw new BizException(1007, "Token 类型错误");
        }
        Long userId = jwtUtil.getUserId(refreshToken);
        String nickname = jwtUtil.getNickname(refreshToken);

        // 2. 校验 Redis 中的 refreshToken 是否一致(防止旧 token 刷新)
        String saved = redisService.get(RedisConstants.USER_REFRESH_TOKEN + userId);
        if (saved == null || !saved.equals(refreshToken)) {
            throw new BizException(1007, "refreshToken 已失效,请重新登录");
        }

        // 3. 生成新 Token 对
        String newAccess = jwtUtil.generateAccessToken(userId, nickname);
        String newRefresh = jwtUtil.generateRefreshToken(userId, nickname);

        // 4. 更新 Redis 中的 refreshToken
        redisService.set(RedisConstants.USER_REFRESH_TOKEN + userId,
                newRefresh, RedisConstants.TTL_REFRESH_TOKEN, TimeUnit.SECONDS);

        User user = userMapper.selectById(userId);
        return LoginVO.builder()
                .accessToken(newAccess)
                .refreshToken(newRefresh)
                .expireIn(jwtUtil.getAccessTokenTtl())
                .userInfo(buildUserInfoVO(user))
                .build();
    }

    @Override
    public void logout(String accessToken, Long userId) {
        // 1. 将 Access Token 加入黑名单(按其剩余有效期)
        Long ttl = jwtUtil.getRemainingExpiration(accessToken);
        if (ttl != null && ttl > 0) {
            redisService.set(RedisConstants.TOKEN_BLACKLIST + accessToken,
                    "1", ttl, TimeUnit.SECONDS);
        }
        // 2. 删除 Redis 中的 refreshToken
        redisService.delete(RedisConstants.USER_REFRESH_TOKEN + userId);
        log.info("[LOGOUT] userId={} 已退出登录", userId);
    }

    /** 执行登录核心逻辑: 生成 Token + 更新登录信息 + 返回 VO */
    private LoginVO doLogin(User user, String clientIp) {
        // 1. 生成双 Token
        String accessToken = jwtUtil.generateAccessToken(user.getId(), user.getNickname());
        String refreshToken = jwtUtil.generateRefreshToken(user.getId(), user.getNickname());

        // 2. refreshToken 存 Redis
        redisService.set(RedisConstants.USER_REFRESH_TOKEN + user.getId(),
                refreshToken, RedisConstants.TTL_REFRESH_TOKEN, TimeUnit.SECONDS);

        // 3. 更新最后登录信息
        userMapper.update(null, new LambdaUpdateWrapper<User>()
                .eq(User::getId, user.getId())
                .set(User::getLastLoginTime, LocalDateTime.now())
                .set(User::getLastLoginIp, clientIp));

        log.info("[LOGIN] userId={} 登录成功 ip={}", user.getId(), clientIp);

        return LoginVO.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .expireIn(jwtUtil.getAccessTokenTtl())
                .userInfo(buildUserInfoVO(user))
                .build();
    }

    private UserInfoVO buildUserInfoVO(User user) {
        String[] levelNames = {"普通", "银卡", "金卡", "钻石"};
        int level = user.getLevel() == null ? 0 : user.getLevel();
        String levelName = level < levelNames.length ? levelNames[level] : "普通";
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

    private String maskPhone(String phone) {
        if (phone == null || phone.length() < 11) return phone;
        return phone.substring(0, 3) + "****" + phone.substring(7);
    }
}
