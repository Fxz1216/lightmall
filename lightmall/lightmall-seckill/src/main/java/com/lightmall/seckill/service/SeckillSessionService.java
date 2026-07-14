package com.lightmall.seckill.service;

import com.lightmall.seckill.model.vo.SeckillSessionVO;

import java.util.List;

/** 秒杀场次服务 */
public interface SeckillSessionService {
    List<SeckillSessionVO> listSessions();
}
