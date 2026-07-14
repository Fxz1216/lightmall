package com.lightmall.seckill.service;

import com.lightmall.seckill.model.vo.SeckillPathVO;

/** 秒杀动态路径服务 - 生成/校验 60s 动态 pathKey */
public interface SeckillPathService {
    SeckillPathVO generatePath(Long seckillId, Long userId);
    void verify(Long seckillId, String pathKey, Long userId);
}
