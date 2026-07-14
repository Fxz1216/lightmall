package com.lightmall.seckill.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SeckillPathVO {
    private String path;       // 完整路径 /seckill/execute?key=xxx
    private String pathKey;    // 纯 key
    private Integer expireIn;  // 过期秒数
}
