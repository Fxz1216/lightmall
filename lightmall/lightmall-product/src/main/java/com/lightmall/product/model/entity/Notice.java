package com.lightmall.product.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.lightmall.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 公告实体
 *
 * <p>对应数据库表 notice。</p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("notice")
public class Notice extends BaseEntity {

    /** 公告标题 */
    private String title;

    /** 公告内容(纯文本/富文本) */
    private String content;

    /** 类型:1-系统公告,2-活动公告 */
    private Integer type;

    /** 状态:0-隐藏,1-显示 */
    private Integer status;
}
