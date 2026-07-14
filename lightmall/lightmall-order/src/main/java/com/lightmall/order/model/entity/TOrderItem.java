package com.lightmall.order.model.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 订单明细实体
 *
 * <p>对应表 t_order_item。该表仅有 create_time(无 update_time / is_deleted),
 * 不继承 {@link com.lightmall.common.base.BaseEntity}。</p>
 */
@Data
@TableName("t_order_item")
public class TOrderItem implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 明细 ID(自增) */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 订单 ID */
    private Long orderId;

    /** 订单号 */
    private String orderNo;

    /** 用户 ID */
    private Long userId;

    /** SPU ID */
    private Long spuId;

    /** SKU ID */
    private Long skuId;

    /** SPU 名称(下单时快照) */
    private String spuName;

    /** SKU 规格描述(下单时快照,如 "黑色 128G") */
    private String skuSpec;

    /** SKU 图片(下单时快照) */
    private String skuImage;

    /** 单价(分,下单时快照) */
    private Integer unitPrice;

    /** 购买数量 */
    private Integer quantity;

    /** 小计金额(分) = unitPrice * quantity */
    private Integer totalPrice;

    /** 创建时间(自动填充) */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
