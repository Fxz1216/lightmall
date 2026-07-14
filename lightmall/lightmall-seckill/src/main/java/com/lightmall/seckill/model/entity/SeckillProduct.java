package com.lightmall.seckill.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("seckill_product")
public class SeckillProduct {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long sessionId;
    private Long skuId;
    private Long spuId;
    private Integer seckillPrice;   // 分
    private Integer seckillStock;
    private Integer limitPerUser;
    private Integer sortOrder;
    private Integer status;
    private LocalDateTime createTime;
}
