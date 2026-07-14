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
public class PaymentStatusVO {
    private String paymentNo;
    private Integer status;
    private String statusText;
    private Integer amount;
    private Integer payMethod;
    private String tradeNo;
    private LocalDateTime callbackTime;
}
