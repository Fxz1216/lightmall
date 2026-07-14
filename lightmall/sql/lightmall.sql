-- ============================================================
-- LightMall 高并发电商系统 - 完整合并脚本
-- 数据库: MySQL 8.0 InnoDB  字符集: utf8mb4
-- 单库: lightmall
-- 合并来源:
--   01_lightmall_schema.sql      (建表)
--   02_lightmall_init_data.sql   (初始化数据)
--   02_test_products.sql         (测试商品)
--   03_seckill_test.sql          (秒杀测试数据 - 已弃用,使用 init_data 版本)
-- 修改要点:
--   1. spu.category_id 允许 NULL
--   2. spu.status 注释扩展为 0-草稿/1-上架/2-下架/3-待审核/4-审核驳回
--   3. 品牌统一编号 1-12, test_products SPU brand_id 重映射
--   4. SPU 1001-1005 图片URL替换为 trae-api-cn.mchost.guru
--   5. 秒杀使用 init_data 的 sku_id(10001/10010/10020)
--   6. 新增测试用户 TestUser / Abc@123456
-- ============================================================

DROP DATABASE IF EXISTS lightmall;
CREATE DATABASE lightmall DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE lightmall;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ============================================================
-- 一、用户域
-- ============================================================

-- 1.1 用户表
CREATE TABLE `user` (
    `id`              BIGINT       NOT NULL AUTO_INCREMENT  COMMENT '用户ID',
    `nickname`        VARCHAR(50)  NOT NULL                 COMMENT '昵称',
    `avatar`          VARCHAR(500) NULL                     COMMENT '头像URL',
    `phone`           VARCHAR(20)  NULL                     COMMENT '手机号(脱敏存储)',
    `phone_masked`    VARCHAR(20)  NULL                     COMMENT '手机号掩码',
    `email`           VARCHAR(100) NULL                     COMMENT '邮箱',
    `password`        VARCHAR(100) NOT NULL                 COMMENT '密码(BCrypt)',
    `gender`          TINYINT(1)   DEFAULT 0                COMMENT '性别:0-未知,1-男,2-女',
    `birthday`        DATE         NULL                     COMMENT '生日',
    `status`          TINYINT(1)   DEFAULT 1                COMMENT '状态:0-禁用,1-正常',
    `level`           TINYINT      DEFAULT 0                COMMENT '会员等级:0-普通,1-银卡,2-金卡,3-钻石',
    `points`          INT          DEFAULT 0                COMMENT '积分',
    `growth_value`    INT          DEFAULT 0                COMMENT '成长值',
    `last_login_time` DATETIME     NULL                     COMMENT '最后登录时间',
    `last_login_ip`   VARCHAR(45)  NULL                     COMMENT '最后登录IP',
    `create_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `is_deleted`      TINYINT(1)   NOT NULL DEFAULT 0       COMMENT '逻辑删除:0-否,1-是',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_phone`  (`phone`),
    UNIQUE KEY `uk_email`  (`email`),
    KEY `idx_level`        (`level`),
    KEY `idx_create_time`  (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户表';

-- 1.2 收货地址表
CREATE TABLE `user_address` (
    `id`              BIGINT       NOT NULL AUTO_INCREMENT  COMMENT '地址ID',
    `user_id`         BIGINT       NOT NULL                 COMMENT '用户ID',
    `receiver_name`   VARCHAR(30)  NOT NULL                 COMMENT '收货人',
    `receiver_phone`  VARCHAR(20)  NOT NULL                 COMMENT '收货人电话',
    `province`        VARCHAR(20)  NOT NULL                 COMMENT '省',
    `city`            VARCHAR(20)  NOT NULL                 COMMENT '市',
    `district`        VARCHAR(20)  NOT NULL                 COMMENT '区/县',
    `detail_address`  VARCHAR(200) NOT NULL                 COMMENT '详细地址',
    `postal_code`     VARCHAR(10)  NULL                     COMMENT '邮编',
    `is_default`      TINYINT(1)   DEFAULT 0                COMMENT '默认地址:0-否,1-是',
    `create_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `is_deleted`      TINYINT(1)   NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户收货地址表';

-- 1.3 积分流水表
CREATE TABLE `points_log` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT,
    `user_id`     BIGINT       NOT NULL,
    `change_type` TINYINT      NOT NULL                 COMMENT '变动类型:1-下单,2-评价,3-签到,4-退款,5-管理员调整',
    `amount`      INT          NOT NULL                 COMMENT '变动数值(正增负减)',
    `balance`     INT          NOT NULL                 COMMENT '变动后余额',
    `biz_id`      VARCHAR(64)  NULL                     COMMENT '关联业务ID',
    `remark`      VARCHAR(200) NULL,
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_user_time` (`user_id`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='积分流水表';

-- ============================================================
-- 二、商品域
-- ============================================================

-- 2.1 商品分类表
CREATE TABLE `category` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT,
    `name`        VARCHAR(50)  NOT NULL,
    `parent_id`   BIGINT       DEFAULT 0,
    `level`       TINYINT      NOT NULL                 COMMENT '层级:1-一级,2-二级,3-三级',
    `sort_order`  INT          DEFAULT 0,
    `icon`        VARCHAR(500) NULL,
    `status`      TINYINT(1)   DEFAULT 1,
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `is_deleted`  TINYINT(1)   NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    KEY `idx_parent`     (`parent_id`),
    KEY `idx_level_sort` (`level`, `sort_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品分类表';

-- 2.2 品牌表
CREATE TABLE `brand` (
    `id`           BIGINT       NOT NULL AUTO_INCREMENT,
    `name`         VARCHAR(100) NOT NULL,
    `logo`         VARCHAR(500) NULL,
    `first_letter` CHAR(1)      NULL,
    `status`       TINYINT(1)   DEFAULT 1,
    `create_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `is_deleted`   TINYINT(1)   NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    KEY `idx_first_letter` (`first_letter`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='品牌表';

-- 2.3 SPU 表
-- 修改: category_id 允许 NULL; status 注释扩展
CREATE TABLE `spu` (
    `id`            BIGINT       NOT NULL AUTO_INCREMENT,
    `name`          VARCHAR(200) NOT NULL,
    `subtitle`      VARCHAR(200) NULL,
    `category_id`   BIGINT       NULL                     COMMENT '分类ID(允许空,用于未分类商品)',
    `brand_id`      BIGINT       NULL,
    `shop_id`       BIGINT       NOT NULL DEFAULT 1,
    `main_image`    VARCHAR(500) NOT NULL,
    `image_list`    JSON         NULL,
    `description`   TEXT         NULL,
    `unit`          VARCHAR(20)  DEFAULT '件',
    `status`        TINYINT(1)   DEFAULT 0                COMMENT '状态:0-草稿,1-上架,2-下架,3-待审核,4-审核驳回',
    `min_price`     INT          NOT NULL DEFAULT 0       COMMENT '最低价格(分)',
    `max_price`     INT          NOT NULL DEFAULT 0       COMMENT '最高价格(分)',
    `total_sales`   INT          DEFAULT 0,
    `total_comment` INT          DEFAULT 0,
    `avg_rating`    DECIMAL(2,1) DEFAULT 0.0,
    `tags`          VARCHAR(500) NULL,
    `create_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `is_deleted`    TINYINT(1)   NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    KEY `idx_category` (`category_id`),
    KEY `idx_shop`     (`shop_id`),
    KEY `idx_status`   (`status`),
    KEY `idx_sales`    (`total_sales`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='SPU表(商品主表)';

-- 2.4 SKU 表
CREATE TABLE `sku` (
    `id`            BIGINT       NOT NULL AUTO_INCREMENT,
    `spu_id`        BIGINT       NOT NULL,
    `sku_code`      VARCHAR(64)  NOT NULL,
    `spec_values`   JSON         NOT NULL                 COMMENT '规格值JSON',
    `price`         INT          NOT NULL                 COMMENT '售价(分)',
    `market_price`  INT          NULL,
    `cost_price`    INT          NULL,
    `stock`         INT          NOT NULL DEFAULT 0,
    `image`         VARCHAR(500) NULL,
    `status`        TINYINT(1)   DEFAULT 1,
    `create_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `is_deleted`    TINYINT(1)   NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_sku_code` (`sku_code`),
    KEY `idx_spu`   (`spu_id`),
    KEY `idx_price` (`price`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='SKU表(库存量单位)';

-- 2.5 规格属性表
CREATE TABLE `spec_attribute` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT,
    `spu_id`      BIGINT       NOT NULL,
    `name`        VARCHAR(50)  NOT NULL,
    `values_json` JSON         NOT NULL,
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_spu` (`spu_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='规格属性表';

-- 2.6 商品图片表
CREATE TABLE `product_image` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT,
    `spu_id`      BIGINT       NOT NULL,
    `image_url`   VARCHAR(500) NOT NULL,
    `sort_order`  INT