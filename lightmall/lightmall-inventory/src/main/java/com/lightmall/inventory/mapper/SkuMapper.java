package com.lightmall.inventory.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lightmall.inventory.model.entity.Sku;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * SKU Mapper
 *
 * <p>提供库存原子扣减/回滚的自定义 SQL,保证 DB 层库存安全。</p>
 *
 * <p>说明: {@code sku} 表无 {@code version} 字段,此处采用
 * {@code stock >= #{quantity}} 条件作为等价的安全兜底(乐观锁思想)。</p>
 */
@Mapper
public interface SkuMapper extends BaseMapper<Sku> {

    /**
     * 原子扣减 DB 库存(确认扣减时调用)
     *
     * <p>条件 {@code stock >= quantity} 保证库存不会被扣成负数,
     * 返回受影响行数:1-成功,0-库存不足或 SKU 不存在。</p>
     */
    @Update("UPDATE sku SET stock = stock - #{quantity} " +
            "WHERE id = #{skuId} AND stock >= #{quantity} AND is_deleted = 0")
    int deductStock(@Param("skuId") Long skuId, @Param("quantity") Integer quantity);

    /**
     * 原子回滚 DB 库存(回滚预扣时调用)
     *
     * <p>库存加回无需上界校验,仅校验 SKU 存在且未删除。</p>
     */
    @Update("UPDATE sku SET stock = stock + #{quantity} " +
            "WHERE id = #{skuId} AND is_deleted = 0")
    int restoreStock(@Param("skuId") Long skuId, @Param("quantity") Integer quantity);
}
