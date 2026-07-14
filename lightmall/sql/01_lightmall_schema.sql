-- ============================================================
-- LightMall 高并发电商系统 - 数据库建表脚本
-- 数据库: MySQL 8.0 InnoDB  字符集: utf8mb4
-- 单库: lightmall
-- 依据: 表结构设计文档.md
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
CREATE TABLE `spu` (
    `id`            BIGINT       NOT NULL AUTO_INCREMENT,
    `name`          VARCHAR(200) NOT NULL,
    `subtitle`      VARCHAR(200) NULL,
    `category_id`   BIGINT       NULL,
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
    `sort_order`  INT          DEFAULT 0,
    `is_main`     TINYINT(1)   DEFAULT 0,
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_spu` (`spu_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品图片表';

-- ============================================================
-- 三、订单域
-- ============================================================

-- 3.1 订单主表
CREATE TABLE `t_order` (
    `id`               BIGINT       NOT NULL                 COMMENT '订单ID(雪花算法)',
    `order_no`         VARCHAR(32)  NOT NULL                 COMMENT '订单号(展示用)',
    `user_id`          BIGINT       NOT NULL,
    `status`           TINYINT      NOT NULL                 COMMENT '0-待支付,1-待发货,2-待收货,3-已完成,4-已关闭,5-售后中',
    `total_amount`     INT          NOT NULL                 COMMENT '商品总金额(分)',
    `discount_amount`  INT          DEFAULT 0,
    `freight_amount`   INT          DEFAULT 0,
    `pay_amount`       INT          NOT NULL                 COMMENT '实付金额(分)',
    `pay_type`         TINYINT      NULL                     COMMENT '支付方式:1-微信,2-支付宝',
    `pay_time`         DATETIME     NULL,
    `pay_trade_no`     VARCHAR(64)  NULL,
    `delivery_type`    TINYINT      DEFAULT 1,
    `delivery_fee`     INT          DEFAULT 0,
    `delivery_no`      VARCHAR(64)  NULL,
    `delivery_company` VARCHAR(30)  NULL,
    `delivery_time`    DATETIME     NULL,
    `receive_time`     DATETIME     NULL,
    `close_time`       DATETIME     NULL,
    `close_reason`     VARCHAR(200) NULL,
    `buyer_remark`     VARCHAR(200) NULL,
    `address_snapshot` JSON         NOT NULL,
    `create_time`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `is_deleted`       TINYINT(1)   NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_order_no`     (`order_no`),
    KEY `idx_user_status`        (`user_id`, `status`),
    KEY `idx_status_time`        (`status`, `create_time`),
    KEY `idx_pay_time`           (`pay_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单主表';

-- 3.2 订单明细表
CREATE TABLE `t_order_item` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT,
    `order_id`    BIGINT       NOT NULL,
    `order_no`    VARCHAR(32)  NOT NULL,
    `user_id`     BIGINT       NOT NULL,
    `spu_id`      BIGINT       NOT NULL,
    `sku_id`      BIGINT       NOT NULL,
    `spu_name`    VARCHAR(200) NOT NULL,
    `sku_spec`    VARCHAR(200) NOT NULL,
    `sku_image`   VARCHAR(500) NULL,
    `unit_price`  INT          NOT NULL,
    `quantity`    INT          NOT NULL,
    `total_price` INT          NOT NULL,
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_order`    (`order_id`),
    KEY `idx_user_spu` (`user_id`, `spu_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单明细表';

-- 3.3 购物车表
CREATE TABLE `cart` (
    `id`          BIGINT   NOT NULL AUTO_INCREMENT,
    `user_id`     BIGINT   NOT NULL,
    `sku_id`      BIGINT   NOT NULL,
    `quantity`    INT      NOT NULL DEFAULT 1,
    `selected`    TINYINT(1) DEFAULT 1,
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_sku` (`user_id`, `sku_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='购物车表';

-- 3.4 订单操作日志
CREATE TABLE `t_order_log` (
    `id`           BIGINT       NOT NULL AUTO_INCREMENT,
    `order_id`     BIGINT       NOT NULL,
    `user_id`      BIGINT       NOT NULL,
    `from_status`  TINYINT      NULL,
    `to_status`    TINYINT      NOT NULL,
    `operate_type` TINYINT      NOT NULL                 COMMENT '1-用户,2-商家,3-系统',
    `operator_id`  BIGINT       NULL,
    `remark`       VARCHAR(500) NULL,
    `create_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_order` (`order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单操作日志';

-- ============================================================
-- 四、支付域
-- ============================================================

-- 4.1 支付流水表
CREATE TABLE `t_payment` (
    `id`             BIGINT       NOT NULL                 COMMENT '支付ID(雪花)',
    `payment_no`     VARCHAR(32)  NOT NULL,
    `order_id`       BIGINT       NOT NULL,
    `order_no`       VARCHAR(32)  NOT NULL,
    `user_id`        BIGINT       NOT NULL,
    `amount`         INT          NOT NULL,
    `pay_method`     TINYINT      NOT NULL                 COMMENT '1-微信,2-支付宝',
    `status`         TINYINT      NOT NULL                 COMMENT '0-待支付,1-成功,2-失败,3-已退款',
    `trade_no`       VARCHAR(64)  NULL,
    `callback_time`  DATETIME     NULL,
    `callback_data`  JSON         NULL,
    `create_time`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_payment_no` (`payment_no`),
    KEY `idx_order` (`order_id`),
    KEY `idx_user`  (`user_id`),
    KEY `idx_trade` (`trade_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='支付流水表';

-- 4.2 退款流水表
CREATE TABLE `t_refund` (
    `id`            BIGINT       NOT NULL AUTO_INCREMENT,
    `refund_no`     VARCHAR(32)  NOT NULL,
    `payment_id`    BIGINT       NOT NULL,
    `order_id`      BIGINT       NOT NULL,
    `user_id`       BIGINT       NOT NULL,
    `refund_amount` INT          NOT NULL,
    `refund_reason` VARCHAR(500) NULL,
    `status`        TINYINT      NOT NULL                 COMMENT '0-待处理,1-退款中,2-已退款,3-已拒绝',
    `apply_time`    DATETIME     NOT NULL,
    `finish_time`   DATETIME     NULL,
    `create_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_refund_no` (`refund_no`),
    KEY `idx_payment` (`payment_id`),
    KEY `idx_order`   (`order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='退款流水表';

-- ============================================================
-- 五、营销域
-- ============================================================

-- 5.1 优惠券模板表
CREATE TABLE `coupon_template` (
    `id`               BIGINT       NOT NULL AUTO_INCREMENT,
    `name`             VARCHAR(100) NOT NULL,
    `type`             TINYINT      NOT NULL                 COMMENT '1-满减券,2-折扣券,3-直减券',
    `discount_value`   INT          NOT NULL,
    `threshold_amount` INT          DEFAULT 0,
    `total_quantity`   INT          NOT NULL,
    `used_quantity`    INT          DEFAULT 0,
    `per_limit`        INT          DEFAULT 1,
    `valid_days`       INT          NOT NULL,
    `start_time`       DATETIME     NULL,
    `end_time`         DATETIME     NULL,
    `scope_type`       TINYINT      DEFAULT 1                COMMENT '1-全场,2-指定分类,3-指定商品',
    `scope_value`      JSON         NULL,
    `status`           TINYINT(1)   DEFAULT 1,
    `create_time`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `is_deleted`       TINYINT(1)   NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    KEY `idx_status_time` (`status`, `start_time`, `end_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='优惠券模板表';

-- 5.2 用户优惠券表
CREATE TABLE `user_coupon` (
    `id`          BIGINT      NOT NULL AUTO_INCREMENT,
    `user_id`     BIGINT      NOT NULL,
    `template_id` BIGINT      NOT NULL,
    `coupon_code` VARCHAR(32) NOT NULL,
    `status`      TINYINT     NOT NULL                 COMMENT '0-未使用,1-已使用,2-已过期,3-已锁定',
    `order_id`    BIGINT      NULL,
    `lock_time`   DATETIME    NULL,
    `use_time`    DATETIME    NULL,
    `expire_time` DATETIME    NOT NULL,
    `create_time` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_coupon_code`  (`coupon_code`),
    KEY `idx_user_status`        (`user_id`, `status`),
    KEY `idx_expire`             (`expire_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户优惠券表';

-- 5.3 秒杀场次表
CREATE TABLE `seckill_session` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT,
    `name`        VARCHAR(100) NOT NULL,
    `start_time`  DATETIME     NOT NULL,
    `end_time`    DATETIME     NOT NULL,
    `status`      TINYINT(1)   DEFAULT 0                COMMENT '0-未开始,1-进行中,2-已结束',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `is_deleted`  TINYINT(1)   NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    KEY `idx_status_time` (`status`, `start_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='秒杀场次表';

-- 5.4 秒杀商品表
CREATE TABLE `seckill_product` (
    `id`             BIGINT    NOT NULL AUTO_INCREMENT,
    `session_id`     BIGINT    NOT NULL,
    `sku_id`         BIGINT    NOT NULL,
    `spu_id`         BIGINT    NOT NULL,
    `seckill_price`  INT       NOT NULL                 COMMENT '秒杀价(分)',
    `seckill_stock`  INT       NOT NULL                 COMMENT '秒杀库存',
    `limit_per_user` INT       DEFAULT 1,
    `sort_order`     INT       DEFAULT 0,
    `status`         TINYINT(1) DEFAULT 1,
    `create_time`    DATETIME  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_session` (`session_id`),
    KEY `idx_sku`     (`sku_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='秒杀商品关联表';

-- ============================================================
-- 六、评论域
-- ============================================================

CREATE TABLE `comment` (
    `id`           BIGINT        NOT NULL AUTO_INCREMENT,
    `user_id`      BIGINT        NOT NULL,
    `order_id`     BIGINT        NOT NULL,
    `spu_id`       BIGINT        NOT NULL,
    `sku_id`       BIGINT        NOT NULL,
    `rating`       TINYINT       NOT NULL                 COMMENT '评分(1-5)',
    `content`      VARCHAR(1000) NULL,
    `images`       JSON          NULL,
    `is_anonymous` TINYINT(1)    DEFAULT 0,
    `reply`        VARCHAR(500)  NULL,
    `reply_time`   DATETIME      NULL,
    `likes`        INT           DEFAULT 0,
    `status`       TINYINT(1)    DEFAULT 1                COMMENT '0-隐藏,1-显示,2-违规',
    `create_time`  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time`  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `is_deleted`   TINYINT(1)    NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    KEY `idx_spu_rating` (`spu_id`, `rating`),
    KEY `idx_user`       (`user_id`),
    KEY `idx_order`      (`order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品评价表';

-- ============================================================
-- 七、商家 & 运营域
-- ============================================================

-- 7.1 店铺表
CREATE TABLE `shop` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT,
    `name`        VARCHAR(100) NOT NULL,
    `logo`        VARCHAR(500) NULL,
    `owner_id`    BIGINT       NOT NULL,
    `phone`       VARCHAR(20)  NOT NULL,
    `description` VARCHAR(500) NULL,
    `status`      TINYINT(1)   DEFAULT 1                COMMENT '0-关闭,1-营业,2-违规冻结',
    `level`       TINYINT      DEFAULT 1,
    `total_sales` INT          DEFAULT 0,
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `is_deleted`  TINYINT(1)   NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    KEY `idx_owner` (`owner_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='店铺表';

-- 7.2 管理员表
CREATE TABLE `admin_user` (
    `id`              BIGINT       NOT NULL AUTO_INCREMENT,
    `username`        VARCHAR(50)  NOT NULL,
    `password`        VARCHAR(100) NOT NULL,
    `real_name`       VARCHAR(30)  NULL,
    `avatar`          VARCHAR(500) NULL,
    `phone`           VARCHAR(20)  NULL,
    `email`           VARCHAR(100) NULL,
    `status`          TINYINT(1)   DEFAULT 1,
    `last_login_time` DATETIME     NULL,
    `last_login_ip`   VARCHAR(45)  NULL,
    `create_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `is_deleted`      TINYINT(1)   NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='管理员表';

-- 7.3 角色表
CREATE TABLE `role` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT,
    `name`        VARCHAR(50)  NOT NULL,
    `code`        VARCHAR(50)  NOT NULL,
    `description` VARCHAR(200) NULL,
    `status`      TINYINT(1)   DEFAULT 1,
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `is_deleted`  TINYINT(1)   NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_code` (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色表';

-- 7.4 权限表
CREATE TABLE `permission` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT,
    `name`        VARCHAR(50)  NOT NULL,
    `code`        VARCHAR(100) NOT NULL,
    `type`        TINYINT      NOT NULL                 COMMENT '1-菜单,2-按钮,3-接口',
    `parent_id`   BIGINT       DEFAULT 0,
    `url`         VARCHAR(200) NULL,
    `icon`        VARCHAR(50)  NULL,
    `sort_order`  INT          DEFAULT 0,
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `is_deleted`  TINYINT      NOT NULL DEFAULT 0       COMMENT '逻辑删除:0-否,1-是',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_code` (`code`),
    KEY `idx_parent` (`parent_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='权限表';

-- 7.5 用户角色关联表
CREATE TABLE `admin_user_role` (
    `id`      BIGINT NOT NULL AUTO_INCREMENT,
    `user_id` BIGINT NOT NULL,
    `role_id` BIGINT NOT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_role` (`user_id`, `role_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户角色关联表';

-- 7.6 角色权限关联表
CREATE TABLE `role_permission` (
    `id`            BIGINT NOT NULL AUTO_INCREMENT,
    `role_id`       BIGINT NOT NULL,
    `permission_id` BIGINT NOT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_role_permission` (`role_id`, `permission_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色权限关联表';

-- 7.7 Banner 轮播图表
CREATE TABLE `banner` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT,
    `title`       VARCHAR(100) NOT NULL,
    `image_url`   VARCHAR(500) NOT NULL,
    `link_url`    VARCHAR(500) NULL,
    `sort_order`  INT          DEFAULT 0,
    `status`      TINYINT(1)   DEFAULT 1,
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `is_deleted`  TINYINT(1)   NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    KEY `idx_status_sort` (`status`, `sort_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Banner轮播图表';

-- 7.8 公告表
CREATE TABLE `notice` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT,
    `title`       VARCHAR(200) NOT NULL,
    `content`     TEXT         NOT NULL,
    `type`        TINYINT      DEFAULT 1                COMMENT '1-系统公告,2-活动公告',
    `status`      TINYINT(1)   DEFAULT 1,
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `is_deleted`  TINYINT(1)   NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    KEY `idx_type_status` (`type`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='公告表';

-- ============================================================
-- 八、秒杀兜底消息表(扩展:本地消息表方案)
-- ============================================================
CREATE TABLE `seckill_order_task` (
    `id`              BIGINT       NOT NULL AUTO_INCREMENT,
    `order_no`        VARCHAR(32)  NOT NULL,
    `seckill_id`      BIGINT       NOT NULL,
    `sku_id`          BIGINT       NOT NULL,
    `user_id`         BIGINT       NOT NULL,
    `quantity`        INT          NOT NULL,
    `seckill_price`   INT          NOT NULL,
    `address_id`      BIGINT       NULL,
    `retry_count`     INT          DEFAULT 0,
    `status`          VARCHAR(20)  NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/SUCCESS/FAILED',
    `next_retry_time` DATETIME     NULL,
    `payload`         JSON         NULL,
    `error_msg`       VARCHAR(500) NULL,
    `create_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_order_no` (`order_no`),
    KEY `idx_status_retry` (`status`, `next_retry_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='秒杀订单异步建单任务表';

SET FOREIGN_KEY_CHECKS = 1;

-- 验证
SELECT CONCAT('建表完成,共 ', COUNT(*), ' 张表') AS info FROM information_schema.tables WHERE table_schema='lightmall';
