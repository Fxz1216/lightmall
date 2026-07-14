package com.lightmall.order.model.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 订单操作日志 VO
 */
@Data
public class OrderLogVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 日志 ID */
    private Long id;

    /** 流转前状态 */
    private Integer fromStatus;

    /** 流转后状态 */
    private Integer toStatus;

    /** 操作类型:1-用户,2-商家,3-系统 */
    private Integer operateType;

    /** 操作人 ID */
    private Long operatorId;

    /** 备注 */
    private String remark;

    /** 创建时间 */
    private LocalDateTime createTime;
}
