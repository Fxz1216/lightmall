package com.lightmall.seckill.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SeckillProductVO {
    private Long id;             // 秒杀商品ID (seckillId)
    private Long sessionId;
    private Long skuId;
    private Long spuId;
    private Integer seckillPrice;
    private Integer seckillStock;
    private Integer limitPerUser;
    private Integer sortOrder;
    private Integer status;
    /** Redis 实时剩余库存 */
    private Integer remainingStock;
    /** 商品名称(Feign 从 product 服务获取) */
    private String spuName;
    /** 商品图片(Feign 从 product 服务获取) */
    private String skuImage;
    /** 原价(分,用于显示划线价) */
    private Integer originalPrice;
}
