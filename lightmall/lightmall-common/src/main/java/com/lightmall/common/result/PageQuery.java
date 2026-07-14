package com.lightmall.common.result;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

/**
 * 分页查询基础参数
 *
 * <p>所有分页接口的查询 DTO 继承此类。</p>
 */
@Data
public class PageQuery {

    /** 页码,默认 1 */
    @Min(value = 1, message = "页码最小为 1")
    private Integer page = 1;

    /** 每页条数,默认 20,最大 100 */
    @Min(value = 1, message = "每页条数最小为 1")
    @Max(value = 100, message = "每页条数最大为 100")
    private Integer size = 20;

    public long offset() {
        return (long) (page - 1) * size;
    }
}
