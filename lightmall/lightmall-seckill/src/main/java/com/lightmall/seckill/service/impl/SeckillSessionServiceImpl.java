package com.lightmall.seckill.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lightmall.common.redis.RedisConstants;
import com.lightmall.common.redis.RedisService;
import com.lightmall.seckill.mapper.SeckillSessionMapper;
import com.lightmall.seckill.model.entity.SeckillSession;
import com.lightmall.seckill.model.vo.SeckillSessionVO;
import com.lightmall.seckill.service.SeckillSessionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class SeckillSessionServiceImpl implements SeckillSessionService {

    private final SeckillSessionMapper sessionMapper;
    private final RedisService redisService;

    @Override
    public List<SeckillSessionVO> listSessions() {
        List<SeckillSession> list = sessionMapper.selectList(
                new LambdaQueryWrapper<SeckillSession>()
                        .eq(SeckillSession::getStatus, 1)  // 进行中
                        .or().gt(SeckillSession::getEndTime, LocalDateTime.now())
                        .orderByAsc(SeckillSession::getStartTime));
        LocalDateTime now = LocalDateTime.now();
        return list.stream().map(s -> {
            int status = s.getStatus();
            long remain = 0;
            if (status == 0) {
                remain = Duration.between(now, s.getStartTime()).getSeconds();
            } else if (status == 1) {
                remain = Duration.between(now, s.getEndTime()).getSeconds();
            }
            return SeckillSessionVO.builder()
                    .id(s.getId())
                    .name(s.getName())
                    .startTime(s.getStartTime())
                    .endTime(s.getEndTime())
                    .status(status)
                    .statusText(new String[]{"未开始", "进行中", "已结束"}[status])
                    .remainSeconds(Math.max(0, remain))
                    .build();
        }).collect(Collectors.toList());
    }
}
