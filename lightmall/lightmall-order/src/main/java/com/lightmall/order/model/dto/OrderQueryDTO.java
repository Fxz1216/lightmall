package com.lightmall.order.model.dto;

import com.lightmall.common.result.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * 订单列表查询 DTO
 *
 * <p>对应接口:GET /order/list。status 不传表示查全部。</p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class OrderQueryDTO extends PageQuery {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 订单状态:0-待支付,1-待发货,2-待收货,3-已完成,4-已关闭;不传查全部 */
    private Integer status;

    /** 起始时间(包含),格式 yyyy-MM-dd HH:mm:ss,按 createTime 过滤 */
    private String startDate;

    /** 结束时间(包含),格式 yyyy-MM-dd HH:mm:ss,按 createTime 过滤 */
    private String endDate;
}
