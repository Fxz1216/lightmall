package com.lightmall.user.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 积分流水实体 - 对应表结构设计文档 1.3 points_log 表
 */
@Data
@TableName("points_log")
public class PointsLog implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    /** 变动类型:1-下单,2-评价,3-签到,4-退款,5-管理员调整 */
    private Integer changeType;

    private Integer amount;

    private Integer balance;

    private String bizId;

    private String remark;

    private LocalDateTime createTime;
}
