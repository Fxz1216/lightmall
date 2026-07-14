-- ============================================================
-- LightMall 初始化数据脚本
-- 依赖: 01_lightmall_schema.sql 已执行
-- ============================================================
USE lightmall;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ============================================================
-- 1. 管理员 + 角色 + 权限
-- ============================================================
-- admin / Abc@123456
INSERT INTO `admin_user` (`username`, `password`, `real_name`, `status`, `create_time`) VALUES
('admin', '$2b$10$hGZcT.4BeMMw5fz9Kj6VmeTIj2O65P3lIvtxSz7G2OWg68I2yT8H6', '系统管理员', 1, NOW());

INSERT INTO `role` (`name`, `code`, `description`, `status`) VALUES
('超级管理员', 'SUPER_ADMIN', '拥有所有权限', 1),
('运营', 'OPERATOR', '运营日常管理', 1),
('商家', 'SHOP_OWNER', '商家管理员', 1);

INSERT INTO `admin_user_role` (`user_id`, `role_id`) VALUES (1, 1);

-- 权限树(简化:菜单 + 按钮)
INSERT INTO `permission` (`name`, `code`, `type`, `parent_id`, `url`, `icon`, `sort_order`) VALUES
('数据大盘',     'admin:dashboard',     1, 0, '/dashboard',         'Odometer',   1),
('用户管理',     'admin:user',          1, 0, '/user',              'User',       2),
('商家管理',     'admin:shop',          1, 0, '/shop',              'Shop',       3),
('活动管理',     'admin:activity',      1, 0, '/activity',          'Calendar',   4),
('商品审核',     'admin:product:audit', 1, 0, '/product-audit',     'Goods',      5),
('权限管理',     'admin:rbac',          1, 0, '/rbac',              'Lock',       6),
('配置中心',     'admin:config',        1, 0, '/config',            'Setting',    7),
('系统公告',     'admin:notice',        1, 0, '/notice',            'Bell',       8);

INSERT INTO `role_permission` (`role_id`, `permission_id`) VALUES
(1,1),(1,2),(1,3),(1,4),(1,5),(1,6),(1,7),(1,8),
(2,1),(2,2),(2,3),(2,4),(2,5),(2,8);

-- ============================================================
-- 2. 店铺(默认1号店铺)
-- ============================================================
INSERT INTO `shop` (`id`, `name`, `logo`, `owner_id`, `phone`, `description`, `status`, `level`) VALUES
(1, 'LightMall 官方旗舰店', 'https://placeholder.co/200x200?text=LightMall', 1, '13800138000', '官方直营 正品保障', 1, 3),
(2, '数码先锋专营店',       'https://placeholder.co/200x200?text=DIGI',     2, '13800138001', '数码 3C 专业卖家', 1, 2);

-- ============================================================
-- 3. 商品分类(三级)
-- ============================================================
-- 一级分类
INSERT INTO `category` (`id`, `name`, `parent_id`, `level`, `sort_order`, `icon`, `status`) VALUES
(1, '手机数码', 0, 1, 1, 'Cellphone', 1),
(2, '家用电器', 0, 1, 2, 'HomeFilled', 1),
(3, '服饰鞋包', 0, 1, 3, 'ShoppingBag', 1),
(4, '美妆个护', 0, 1, 4, 'MagicStick', 1),
(5, '食品酒水', 0, 1, 5, 'Food', 1);

-- 二级分类(手机数码下)
INSERT INTO `category` (`id`, `name`, `parent_id`, `level`, `sort_order`, `status`) VALUES
(10, '智能手机', 1, 2, 1, 1),
(11, '平板电脑', 1, 2, 2, 1),
(12, '智能穿戴', 1, 2, 3, 1),
(13, '电脑办公', 1, 2, 4, 1),
(20, '大家电',   2, 2, 1, 1),
(21, '厨房电器', 2, 2, 2, 1);

-- 三级分类
INSERT INTO `category` (`id`, `name`, `parent_id`, `level`, `sort_order`, `status`) VALUES
(100, '5G手机',     10, 3, 1, 1),
(101, '游戏手机',   10, 3, 2, 1),
(102, '拍照手机',   10, 3, 3, 1),
(110, 'Android平板', 11, 3, 1, 1),
(120, '智能手表',   12, 3, 1, 1),
(130, '轻薄本',     13, 3, 1, 1),
(200, '冰箱',       20, 3, 1, 1),
(210, '电饭煲',     21, 3, 1, 1);

-- ============================================================
-- 4. 品牌
-- ============================================================
INSERT INTO `brand` (`id`, `name`, `logo`, `first_letter`, `status`) VALUES
(1, 'Apple',  'https://placeholder.co/200x200?text=Apple', 'A', 1),
(2, '华为',   'https://placeholder.co/200x200?text=HUAWEI','H', 1),
(3, '小米',   'https://placeholder.co/200x200?text=MI',    'X', 1),
(4, 'OPPO',   'https://placeholder.co/200x200?text=OPPO',  'O', 1),
(5, 'vivo',   'https://placeholder.co/200x200?text=vivo',  'V', 1),
(6, '美的',   'https://placeholder.co/200x200?text=MIDEA', 'M', 1);

-- ============================================================
-- 5. SPU 商品主表 + SKU + 规格属性 + 商品图片
-- ============================================================
INSERT INTO `spu` (`id`, `name`, `subtitle`, `category_id`, `brand_id`, `shop_id`, `main_image`, `image_list`, `description`, `unit`, `status`, `min_price`, `max_price`, `total_sales`, `total_comment`, `avg_rating`, `tags`) VALUES
(1001, 'iPhone 15 Pro Max 256G 钛金属原色', 'A17 Pro 芯片 钛金属设计 5倍长焦', 100, 1, 1, 'https://placeholder.co/600x600?text=iPhone15PM',
 '["https://placeholder.co/600x600?text=iPhone15PM-1","https://placeholder.co/600x600?text=iPhone15PM-2","https://placeholder.co/600x600?text=iPhone15PM-3"]',
 '<h3>iPhone 15 Pro Max</h3><p>钛金属设计,史上最轻的 Pro Max。A17 Pro 芯片,游戏性能跃升。4800 万像素主摄,5 倍长焦。</p>', '件', 1, 899900, 1199900, 5200, 320, 4.8, '新品,热卖'),

(1002, '华为 Mate 60 Pro 12+512G', '麒麟 9000S 卫星通话', 100, 2, 1, 'https://placeholder.co/600x600?text=Mate60Pro',
 '["https://placeholder.co/600x600?text=Mate60Pro-1","https://placeholder.co/600x600?text=Mate60Pro-2"]',
 '<h3>华为 Mate 60 Pro</h3><p>全球首发支持卫星通话。昆仑玻璃,玄武架构。</p>', '件', 1, 649900, 799900, 8800, 560, 4.9, '热卖,国产之光'),

(1003, '小米 14 Ultra 16+512G', '徕卡光学 骁龙8Gen3', 100, 3, 1, 'https://placeholder.co/600x600?text=MI14Ultra',
 '["https://placeholder.co/600x600?text=MI14Ultra-1","https://placeholder.co/600x600?text=MI14Ultra-2"]',
 '<h3>小米 14 Ultra</h3><p>徕卡四摄,骁龙 8 Gen 3。</p>', '件', 1, 599900, 699900, 3500, 210, 4.7, '新品'),

(1004, 'MacBook Air M3 13寸 8+256G', 'M3 芯片 18小时续航', 130, 1, 1, 'https://placeholder.co/600x600?text=MBA-M3',
 '["https://placeholder.co/600x600?text=MBA-M3-1"]',
 '<h3>MacBook Air M3</h3><p>M3 芯片,轻薄便携。</p>', '台', 1, 799900, 999900, 1200, 88, 4.9, '办公'),

(1005, '美的电饭煲 4L 智能预约', 'IH 电磁加热 不粘内胆', 210, 6, 2, 'https://placeholder.co/600x600?text=Midea-Rice',
 '["https://placeholder.co/600x600?text=Midea-Rice-1"]',
 '<h3>美的电饭煲</h3><p>4L 大容量,IH 加热。</p>', '台', 1, 29900, 49900, 9800, 1200, 4.6, '家居');

-- 规格属性(以 iPhone 15 Pro Max 为例)
INSERT INTO `spec_attribute` (`spu_id`, `name`, `values_json`) VALUES
(1001, '颜色', '["原色钛金属","蓝色钛金属","白色钛金属","黑色钛金属"]'),
(1001, '存储', '["256G","512G","1T"]'),
(1002, '颜色', '["雅川青","白沙银","南糯紫","雅丹黑"]'),
(1002, '存储', '["256G","512G","1T"]'),
(1003, '颜色', '["黑色","白色","龙晶蓝"]'),
(1003, '存储', '["256G","512G","1T"]');

-- SKU(以 iPhone 15 Pro Max 为例,4 颜色 x 3 存储 = 12 个 SKU)
INSERT INTO `sku` (`id`, `spu_id`, `sku_code`, `spec_values`, `price`, `market_price`, `cost_price`, `stock`, `image`, `status`) VALUES
(10001, 1001, 'IP15PM-256-原色', '{"颜色":"原色钛金属","存储":"256G"}', 899900, 999900, 820000, 120, 'https://placeholder.co/300x300?text=IP15PM-256-原色', 1),
(10002, 1001, 'IP15PM-512-原色', '{"颜色":"原色钛金属","存储":"512G"}', 999900, 1099900, 910000, 80,  'https://placeholder.co/300x300?text=IP15PM-512-原色', 1),
(10003, 1001, 'IP15PM-1T-原色',  '{"颜色":"原色钛金属","存储":"1T"}',   1199900, 1299900, 1100000, 30, 'https://placeholder.co/300x300?text=IP15PM-1T-原色', 1),
(10004, 1001, 'IP15PM-256-蓝色', '{"颜色":"蓝色钛金属","存储":"256G"}', 899900, 999900, 820000, 100, 'https://placeholder.co/300x300?text=IP15PM-256-蓝色', 1),
(10005, 1001, 'IP15PM-512-蓝色', '{"颜色":"蓝色钛金属","存储":"512G"}', 999900, 1099900, 910000, 60,  'https://placeholder.co/300x300?text=IP15PM-512-蓝色', 1),
(10006, 1001, 'IP15PM-256-白色', '{"颜色":"白色钛金属","存储":"256G"}', 899900, 999900, 820000, 90,  'https://placeholder.co/300x300?text=IP15PM-256-白色', 1),

(10010, 1002, 'MT60P-512-雅川青', '{"颜色":"雅川青","存储":"512G"}', 649900, 699900, 580000, 200, 'https://placeholder.co/300x300?text=MT60P-512-青', 1),
(10011, 1002, 'MT60P-1T-雅川青',  '{"颜色":"雅川青","存储":"1T"}',   799900, 849900, 720000, 100, 'https://placeholder.co/300x300?text=MT60P-1T-青', 1),

(10020, 1003, 'MI14U-512-黑色', '{"颜色":"黑色","存储":"512G"}', 599900, 649900, 540000, 150, 'https://placeholder.co/300x300?text=MI14U-512-黑', 1),
(10021, 1003, 'MI14U-1T-黑色',  '{"颜色":"黑色","存储":"1T"}',   699900, 749900, 630000, 80,  'https://placeholder.co/300x300?text=MI14U-1T-黑', 1),

(10030, 1004, 'MBA-M3-256', '{"配置":"8G+256G"}', 799900, 899900, 730000, 60, 'https://placeholder.co/300x300?text=MBA-M3-256', 1),
(10040, 1005, 'MIDEA-RICE-4L', '{"容量":"4L"}', 29900, 49900, 22000, 500, 'https://placeholder.co/300x300?text=RICE', 1);

-- 商品图片(主图标记)
INSERT INTO `product_image` (`spu_id`, `image_url`, `sort_order`, `is_main`) VALUES
(1001, 'https://placeholder.co/600x600?text=iPhone15PM-1', 1, 1),
(1001, 'https://placeholder.co/600x600?text=iPhone15PM-2', 2, 0),
(1001, 'https://placeholder.co/600x600?text=iPhone15PM-3', 3, 0);

-- ============================================================
-- 6. 优惠券模板
-- ============================================================
INSERT INTO `coupon_template` (`id`, `name`, `type`, `discount_value`, `threshold_amount`, `total_quantity`, `used_quantity`, `per_limit`, `valid_days`, `start_time`, `end_time`, `scope_type`, `status`) VALUES
(1, '新人满100减20', 1, 2000,  10000,  10000, 0, 1, 30, '2026-06-01 00:00:00', '2026-12-31 23:59:59', 1, 1),
(2, '满1000减100',   1, 10000, 100000, 5000,  0, 2, 15, '2026-06-01 00:00:00', '2026-12-31 23:59:59', 1, 1),
(3, '数码9折券',     2, 90,    0,      2000,  0, 1, 7,  '2026-06-01 00:00:00', '2026-12-31 23:59:59', 2, 1),
(4, '直减50元',      3, 5000,  0,      3000,  0, 1, 10, '2026-06-01 00:00:00', '2026-12-31 23:59:59', 1, 1);

-- ============================================================
-- 7. Banner 轮播图
-- ============================================================
INSERT INTO `banner` (`title`, `image_url`, `link_url`, `sort_order`, `status`) VALUES
('iPhone 15 Pro Max 钛金属首发', 'https://placeholder.co/1200x400?text=iPhone15PM-Banner', '/product/1001', 1, 1),
('华为 Mate 60 卫星通话',         'https://placeholder.co/1200x400?text=Mate60-Banner',    '/product/1002', 2, 1),
('618 年中大促 全场满减',          'https://placeholder.co/1200x400?text=618-Banner',      '/coupon',       3, 1);

-- ============================================================
-- 8. 系统公告
-- ============================================================
INSERT INTO `notice` (`title`, `content`, `type`, `status`) VALUES
('618 年中大促活动开启', '亲爱的用户,LightMall 618 年中大促活动正式开启,跨店满减,新人专享券,更有秒杀专场等你参与!', 2, 1),
('系统升级公告',         '为提供更优质的服务,系统将于每周三 03:00-05:00 进行例行维护,期间部分功能可能不可用,敬请谅解。', 1, 1);

-- ============================================================
-- 9. 秒杀场次 + 秒杀商品(库存 50/100/200 用于压测)
-- ============================================================
-- 场次1: 当前时段进行中(覆盖 NOW() 前 1 小时到后 2 小时)
INSERT INTO `seckill_session` (`id`, `name`, `start_time`, `end_time`, `status`) VALUES
(1, '618 限时秒杀 10点场', DATE_SUB(NOW(), INTERVAL 1 HOUR), DATE_ADD(NOW(), INTERVAL 2 HOUR), 1),
(2, '618 限时秒杀 20点场', DATE_ADD(NOW(), INTERVAL 6 HOUR),  DATE_ADD(NOW(), INTERVAL 9 HOUR),  0);

-- 秒杀商品: 3 个 SKU,库存分别 50/100/200
INSERT INTO `seckill_product` (`id`, `session_id`, `sku_id`, `spu_id`, `seckill_price`, `seckill_stock`, `limit_per_user`, `sort_order`, `status`) VALUES
(1, 1, 10001, 1001, 799900,  50,  1, 1, 1),  -- iPhone 15 PM 256G 原色  秒杀价7999 库存50
(2, 1, 10010, 1002, 599900,  100, 1, 2, 1),  -- Mate 60 Pro 512G 雅川青 秒杀价5999 库存100(压测主用)
(3, 1, 10020, 1003, 499900,  200, 1, 3, 1);  -- 小米 14 Ultra 512G 黑色  秒杀价4999 库存200

SET FOREIGN_KEY_CHECKS = 1;

-- ============================================================
-- 验证
-- ============================================================
SELECT
  (SELECT COUNT(*) FROM admin_user)             AS admin_cnt,
  (SELECT COUNT(*) FROM category)               AS category_cnt,
  (SELECT COUNT(*) FROM brand)                  AS brand_cnt,
  (SELECT COUNT(*) FROM spu)                    AS spu_cnt,
  (SELECT COUNT(*) FROM sku)                    AS sku_cnt,
  (SELECT COUNT(*) FROM coupon_template)        AS coupon_cnt,
  (SELECT COUNT(*) FROM banner)                 AS banner_cnt,
  (SELECT COUNT(*) FROM notice)                 AS notice_cnt,
  (SELECT COUNT(*) FROM seckill_session)        AS seckill_session_cnt,
  (SELECT COUNT(*) FROM seckill_product)        AS seckill_product_cnt;
