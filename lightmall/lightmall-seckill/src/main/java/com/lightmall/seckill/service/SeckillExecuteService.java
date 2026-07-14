package com.lightmall.seckill.service;

import com.lightmall.seckill.model.dto.SeckillExecuteDTO;
import com.lightmall.seckill.model.vo.SeckillResultVO;

/** 秒杀执行服务 - 三重门核心 */
public interface SeckillExecuteService {
    SeckillResultVO execute(SeckillExecuteDTO dto, Long userId);
    SeckillResultVO getResult(String orderNo, Long userId);
}
