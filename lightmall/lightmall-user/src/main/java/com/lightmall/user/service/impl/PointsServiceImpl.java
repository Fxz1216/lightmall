package com.lightmall.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.lightmall.common.exception.BizException;
import com.lightmall.common.redis.RedisConstants;
import com.lightmall.common.redis.RedisService;
import com.lightmall.user.mapper.PointsLogMapper;
import com.lightmall.user.mapper.UserMapper;
import com.lightmall.user.model.entity.PointsLog;
import com.lightmall.user.model.entity.User;
import com.lightmall.user.service.PointsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;

/**
 * 积分服务实现
 *
 * <p>addPoints 事务内:更新 user.points + 插入 points_log(balance=新余额)。</p>
 * <p>签到防重: Redis SETNX lm:user:sign:{userId}:{date},当天唯一,有效期 1 天。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PointsServiceImpl implements PointsService {

    private final UserMapper userMapper;
    private final PointsLogMapper pointsLogMapper;
    private final RedisService redisService;

    /** 每日签到赠送积分 */
    private static final int SIGN_POINTS = 5;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addPoints(Long userId, int amount, int changeType, String bizId, String remark) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(1004, "用户不存在");
        }
        int current = user.getPoints() == null ? 0 : user.getPoints();
        int newBalance = current + amount;

        // 更新用户积分
        userMapper.update(null, new LambdaUpdateWrapper<User>()
                .eq(User::getId, userId)
                .set(User::getPoints, newBalance));

        // 插入积分流水
        PointsLog pointsLog = new PointsLog();
        pointsLog.setUserId(userId);
        pointsLog.setChangeType(changeType);
        pointsLog.setAmount(amount);
        pointsLog.setBalance(newBalance);
        pointsLog.setBizId(bizId);
        pointsLog.setRemark(remark);
        pointsLog.setCreateTime(LocalDateTime.now());
        pointsLogMapper.insert(pointsLog);

        log.info("[POINTS] userId={} amount={} type={} bizId={} balance={}", userId, amount, changeType, bizId, newBalance);
    }

    @Override
    public boolean checkAndSign(Long userId) {
        String date = LocalDate.now().toString();
        String key = RedisConstants.PREFIX + "user:sign:" + userId + ":" + date;
        // SETNX 防重,有效期 1 天
        Boolean ok = redisService.setIfAbsent(key, "1", 1, TimeUnit.DAYS);
        if (Boolean.TRUE.equals(ok)) {
            addPoints(userId, SIGN_POINTS, 3, "SIGN:" + date, "每日签到");
            log.info("[SIGN] 用户签到成功 userId={} date={}", userId, date);
            return true;
        }
        return false;
    }
}
