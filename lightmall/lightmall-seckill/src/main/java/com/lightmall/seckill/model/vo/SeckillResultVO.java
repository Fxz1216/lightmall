package com.lightmall.seckill.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SeckillResultVO {
    private String orderNo;
    private String status;   // WAIT_PAY / WAITING / FAILED
    private String message;
}
