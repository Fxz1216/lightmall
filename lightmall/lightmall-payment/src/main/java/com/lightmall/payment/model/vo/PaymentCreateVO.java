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
public class PaymentCreateVO {
    private String paymentNo;
    private String payUrl;
    private Integer amount;
    private LocalDateTime expireTime;
}
