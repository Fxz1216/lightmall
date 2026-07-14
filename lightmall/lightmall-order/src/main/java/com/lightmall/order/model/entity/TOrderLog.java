package com.lightmall.order.model.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 订单操作日志实体
 *
 * <p>对应表 t_order_log。记录订单状态每一次流转,用于审计与追溯。
 * 该表仅有 create_time,不继承 {@link com.lightmall.common.base.BaseEntity}。</p>
 */
@Data
@TableName("t_order_log")
public class TOrderLog implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 日志 ID(自增) */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 订单 ID */
    private Long orderId;

    /** 用户 ID */
    private Long userId;

    /** 流转前状态(null 表示初始创建) */
    private Integer fromStatus;

    /** 流转后状态 */
    private Integer toStatus;

    /** 操作类型:1-用户,2-商家,3-系统 */
    private Integer operateType;

    /** 操作人 ID(系统操作时可为 null) */
    private Long operatorId;

    /** 备注 */
    private String remark;

    /** 创建时间(自动填充) */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
