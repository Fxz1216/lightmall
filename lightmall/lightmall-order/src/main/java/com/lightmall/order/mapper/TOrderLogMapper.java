package com.lightmall.order.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lightmall.order.model.entity.TOrderLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * 订单操作日志 Mapper
 */
@Mapper
public interface TOrderLogMapper extends BaseMapper<TOrderLog> {
}
