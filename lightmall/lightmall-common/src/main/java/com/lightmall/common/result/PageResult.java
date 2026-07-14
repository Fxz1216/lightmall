package com.lightmall.common.result;

import com.baomidou.mybatisplus.core.metadata.IPage;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Collections;
import java.util.List;

/**
 * 分页响应结果
 *
 * <pre>
 * {
 *   "records": [],
 *   "total": 100,
 *   "page": 1,
 *   "size": 20,
 *   "pages": 5
 * }
 * </pre>
 */
@Data
public class PageResult<T> implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 数据列表 */
    private List<T> records;

    /** 总条数 */
    private Long total;

    /** 当前页 */
    private Long page;

    /** 每页条数 */
    private Long size;

    /** 总页数 */
    private Long pages;

    public PageResult() {
        this.records = Collections.emptyList();
    }

    public PageResult(List<T> records, Long total, Long page, Long size) {
        this.records = records;
        this.total = total;
        this.page = page;
        this.size = size;
        this.pages = size == 0 ? 0L : (total + size - 1) / size;
    }

    /**
     * 从 MyBatis-Plus IPage 构造
     */
    public static <T> PageResult<T> of(IPage<T> page) {
        return new PageResult<>(page.getRecords(), page.getTotal(), page.getCurrent(), page.getSize());
    }

    public static <T, R> PageResult<R> of(IPage<T> page, List<R> records) {
        return new PageResult<>(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    public static <T> PageResult<T> empty(Long page, Long size) {
        return new PageResult<>(Collections.emptyList(), 0L, page, size);
    }
}
