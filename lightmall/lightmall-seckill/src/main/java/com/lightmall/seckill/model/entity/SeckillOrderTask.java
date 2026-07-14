package com.lightmall.seckill.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 秒杀订单异步建单任务表(本地消息表) */
@Data
@TableName("seckill_order_task")
public class SeckillOrderTask {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String orderNo;
    private Long seckillId;
    private Long skuId;
    private Long userId;
    private Integer quantity;
    private Integer seckillPrice;
    private Long addressId;
    private Integer retryCount;
    private String status;       // PENDING / SUCCESS / FAILED
    private LocalDateTime nextRetryTime;
    private String payload;
    private String errorMsg;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
