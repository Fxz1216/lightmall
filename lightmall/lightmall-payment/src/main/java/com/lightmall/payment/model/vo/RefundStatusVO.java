package com.lightmall.payment.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RefundStatusVO {
    private String refundNo;
    private Integer status;
    private String statusText;
    private Integer refundAmount;
    private String refundReason;
    private LocalDateTime applyTime;
    private LocalDateTime finishTime;
}
