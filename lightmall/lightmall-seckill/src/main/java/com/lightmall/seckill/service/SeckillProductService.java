package com.lightmall.seckill.service;

import com.lightmall.seckill.model.entity.SeckillProduct;
import com.lightmall.seckill.model.vo.SeckillProductVO;

import java.util.List;

/** 秒杀商品服务 */
public interface SeckillProductService {
    List<SeckillProductVO> listBySession(Long sessionId);
    SeckillProduct getById(Long seckillId);
    SeckillProductVO getVO(Long seckillId);
}
