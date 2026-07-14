package com.lightmall.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.lightmall.common.exception.BizException;
import com.lightmall.common.jwt.JwtUtil;
import com.lightmall.common.redis.RedisConstants;
import com.lightmall.common.redis.RedisService;
import com.lightmall.common.util.PasswordUtils;
import com.lightmall.user.mapper.AdminUserMapper;
import com.lightmall.user.model.dto.AdminLoginDTO;
import com.lightmall.user.model.entity.AdminUser;
import com.lightmall.user.model.vo.AdminLoginVO;
import com.lightmall.user.service.AdminAuthService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;

/**
 * 管理员认证服务实现
 *
 * <p>查询 admin_user 表,校验密码后签发 JWT 双 Token。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminAuthServiceImpl implements AdminAuthService {

    private final AdminUserMapper adminUserMapper;
    private final JwtUtil jwtUtil;
    private final RedisService redisService;

    @Override
    public AdminLoginVO login(AdminLoginDTO dto, String clientIp) {
        // 1. 查询管理员
        AdminUser admin = adminUserMapper.selectOne(
                new LambdaQueryWrapper<AdminUser>().eq(AdminUser::getUsername, dto.getUsername()));
        if (admin == null) {
            throw new BizException(1004, "账号不存在");
        }
        // 2. 校验密码
        if (!PasswordUtils.matches(dto.getPassword(), admin.getPassword())) {
            throw new BizException(1005, "用户名或密码错误");
        }
        // 3. 校验状态
        if (admin.getStatus() == null || admin.getStatus() == 0) {
            throw new BizException(1006, "账号已被禁用,请联系超级管理员");
        }

        // 4. 生成双 Token(nickname 用 realName 或 username)
        String nickname = admin.getRealName() != null ? admin.getRealName() : admin.getUsername();
        // 管理员 userId 使用负数区分,避免与普通用户冲突(admin.id 为正,加 100000 偏移到独立区间)
        Long adminTokenId = 100000L + admin.getId();
        String accessToken = jwtUtil.generateAccessToken(adminTokenId, nickname);
        String refreshToken = jwtUtil.generateRefreshToken(adminTokenId, nickname);

        // 5. refreshToken 存 Redis
        redisService.set(RedisConstants.USER_REFRESH_TOKEN + adminTokenId,
                refreshToken, RedisConstants.TTL_REFRESH_TOKEN, TimeUnit.SECONDS);

        // 6. 更新最后登录信息
        adminUserMapper.update(null, new LambdaUpdateWrapper<AdminUser>()
                .eq(AdminUser::getId, admin.getId())
                .set(AdminUser::getLastLoginTime, LocalDateTime.now())
                .set(AdminUser::getLastLoginIp, clientIp));

        log.info("[ADMIN-LOGIN] adminId={} username={} ip={}", admin.getId(), admin.getUsername(), clientIp);

        return AdminLoginVO.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .expireIn(jwtUtil.getAccessTokenTtl())
                .userInfo(AdminLoginVO.AdminUserInfoVO.builder()
                        .userId(admin.getId())
                        .username(admin.getUsername())
                        .realName(admin.getRealName())
                        .avatar(admin.getAvatar())
                        .build())
                .build();
    }
}
