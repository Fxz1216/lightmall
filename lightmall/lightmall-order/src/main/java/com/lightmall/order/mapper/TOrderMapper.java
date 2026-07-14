package com.lightmall.order.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lightmall.order.model.entity.TOrder;
import org.apache.ibatis.annotations.Mapper;

/**
 * 订单主表 Mapper
 */
@Mapper
public interface TOrderMapper extends BaseMapper<TOrder> {
}
