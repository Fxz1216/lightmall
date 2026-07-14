package com.lightmall.seckill.model.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class SeckillExecuteDTO {
    @NotNull(message = "秒杀商品ID不能为空")
    private Long seckillId;
    @NotBlank(message = "pathKey不能为空")
    private String pathKey;
    @NotNull(message = "购买数量不能为空")
    @Min(value = 1, message = "购买数量至少1")
    @Max(value = 5, message = "单次最多购买5件")
    private Integer quantity;
    private Long addressId;
}
