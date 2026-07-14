-- ============================================================
-- LightMall 测试商品数据 - 覆盖各分类用于测试分类筛选
-- ============================================================
USE lightmall;

-- 品牌数据(如不存在则插入)
INSERT IGNORE INTO `brand` (`id`, `name`, `logo`, `first_letter`, `status`) VALUES
(1, '华为',   '', 'H', 1),
(2, '小米',   '', 'X', 1),
(3, '苹果',   '', 'P', 1),
(4, '美的',   '', 'M', 1),
(5, '海尔',   '', 'H', 1),
(6, '格力',   '', 'G', 1),
(7, '耐克',   '', 'N', 1),
(8, '阿迪达斯','', 'A', 1),
(9, '欧莱雅', '', 'O', 1),
(10,'三只松鼠','', 'S', 1);

-- 为缺少三级分类的一级分类补充子分类(服饰鞋包/美妆个护/食品酒水)
-- 服饰鞋包(3) → 服装(30) → T恤(300)
INSERT INTO `category` (`id`, `name`, `parent_id`, `level`, `sort_order`, `status`) VALUES
(30, '服装',     3, 2, 1, 1),
(31, '鞋靴',     3, 2, 2, 1),
(300,'T恤',     30, 3, 1, 1),
(310,'运动鞋',  31, 3, 1, 1)
ON DUPLICATE KEY UPDATE name=VALUES(name);

-- 美妆个护(4) → 护肤(40) → 面膜(400)
INSERT INTO `category` (`id`, `name`, `parent_id`, `level`, `sort_order`, `status`) VALUES
(40, '护肤',     4, 2, 1, 1),
(400,'面膜',    40, 3, 1, 1)
ON DUPLICATE KEY UPDATE name=VALUES(name);

-- 食品酒水(5) → 零食(50) → 坚果(500)
INSERT INTO `category` (`id`, `name`, `parent_id`, `level`, `sort_order`, `status`) VALUES
(50, '零食',     5, 2, 1, 1),
(500,'坚果',    50, 3, 1, 1)
ON DUPLICATE KEY UPDATE name=VALUES(name);

-- SPU 商品数据(价格单位:分)
-- 手机数码(1): 5G手机(100) + 平板(110) + 手表(120) + 轻薄本(130)
INSERT INTO `spu` (`id`,`name`,`subtitle`,`category_id`,`brand_id`,`shop_id`,`main_image`,`description`,`status`,`min_price`,`max_price`,`total_sales`,`avg_rating`,`total_comment`,`tags`) VALUES
(101, '华为 Mate 60 Pro',     '麒麟芯片 卫星通话',     100, 1, 1, 'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=smartphone%20black%20product%20photo&image_size=square', '旗舰手机', 1, 649900, 699900, 5200, 4.8, 320, '新品,热销'),
(102, '小米 14 Ultra',        '徕卡光学 骁龙8Gen3',    100, 2, 1, 'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=smartphone%20white%20product%20photo&image_size=square', '影像旗舰', 1, 599900, 649900, 3800, 4.7, 210, '热销'),
(103, 'iPhone 15 Pro Max',    'A17 Pro 钛金属',        100, 3, 1, 'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=iphone%20titanium%20product%20photo&image_size=square', '苹果旗舰', 1, 899900, 999900, 8900, 4.9, 760, '新品,热销'),
(111, 'iPad Pro 12.9',        'M2芯片 Liquid Retina',  110, 3, 1, 'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=tablet%20silver%20product%20photo&image_size=square', '专业平板', 1, 799900, 949900, 2100, 4.8, 150, '热销'),
(121, '华为 Watch GT4',       '14天续航 健康监测',     120, 1, 1, 'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=smartwatch%20black%20product%20photo&image_size=square', '智能手表', 1, 148800, 198800, 1500, 4.6, 89, '新品'),
(131, 'MacBook Air M3',       '轻薄本 18小时续航',     130, 3, 1, 'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=laptop%20silver%20product%20photo&image_size=square', '苹果笔记本', 1, 899900, 1049900, 3200, 4.9, 280, '热销')
ON DUPLICATE KEY UPDATE name=VALUES(name);

-- 家用电器(2): 冰箱(200) + 电饭煲(210)
INSERT INTO `spu` (`id`,`name`,`subtitle`,`category_id`,`brand_id`,`shop_id`,`main_image`,`description`,`status`,`min_price`,`max_price`,`total_sales`,`avg_rating`,`total_comment`,`tags`) VALUES
(201, '海尔 535L 法式四门冰箱', '风冷无霜 变频',        200, 5, 1, 'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=refrigerator%20silver%20product%20photo&image_size=square', '大容量冰箱', 1, 329900, 429900, 1800, 4.7, 120, '热销'),
(211, '美的 IH 电饭煲 4L',      '柴火饭 球釜内胆',      210, 4, 1, 'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=rice%20cooker%20white%20product%20photo&image_size=square', '智能电饭煲', 1, 39900, 49900, 4500, 4.8, 320, '新品,热销'),
(212, '格力 1.5匹 变频空调',    '新一级能效 冷暖',      200, 6, 1, 'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=air%20conditioner%20white%20product%20photo&image_size=square', '节能空调', 1, 219900, 289900, 2600, 4.6, 180, '热销')
ON DUPLICATE KEY UPDATE name=VALUES(name);

-- 服饰鞋包(3): T恤(300) + 运动鞋(310)
INSERT INTO `spu` (`id`,`name`,`subtitle`,`category_id`,`brand_id`,`shop_id`,`main_image`,`description`,`status`,`min_price`,`max_price`,`total_sales`,`avg_rating`,`total_comment`,`tags`) VALUES
(301, '耐克 Dri-FIT 运动T恤',  '速干透气 男女同款',    300, 7, 1, 'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=tshirt%20black%20product%20photo&image_size=square', '运动短袖', 1, 19900, 24900, 6700, 4.7, 450, '热销'),
(311, '阿迪达斯 Ultraboost',   'BOOST中底 跑步鞋',     310, 8, 1, 'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=running%20shoes%20white%20product%20photo&image_size=square', '专业跑鞋', 1, 89900, 129900, 3200, 4.8, 210, '新品,热销')
ON DUPLICATE KEY UPDATE name=VALUES(name);

-- 美妆个护(4): 面膜(400)
INSERT INTO `spu` (`id`,`name`,`subtitle`,`category_id`,`brand_id`,`shop_id`,`main_image`,`description`,`status`,`min_price`,`max_price`,`total_sales`,`avg_rating`,`total_comment`,`tags`) VALUES
(401, '欧莱雅 安瓶面膜 10片装', '玻尿酸 补水保湿',     400, 9, 1, 'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=face%20mask%20skincare%20product%20photo&image_size=square', '护肤面膜', 1, 15900, 19900, 9800, 4.6, 680, '热销')
ON DUPLICATE KEY UPDATE name=VALUES(name);

-- 食品酒水(5): 坚果(500)
INSERT INTO `spu` (`id`,`name`,`subtitle`,`category_id`,`brand_id`,`shop_id`,`main_image`,`description`,`status`,`min_price`,`max_price`,`total_sales`,`avg_rating`,`total_comment`,`tags`) VALUES
(501, '三只松鼠 每日坚果 750g', '7种坚果 混合装',      500, 10, 1, 'https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=nuts%20snack%20package%20product%20photo&image_size=square', '混合坚果', 1, 6900, 8900, 15000, 4.8, 1200, '新品,热销')
ON DUPLICATE KEY UPDATE name=VALUES(name);

-- SKU 数据(每个 SPU 至少一个 SKU)
INSERT INTO `sku` (`spu_id`,`sku_code`,`spec_values`,`price`,`market_price`,`stock`,`status`) VALUES
(101, 'SKU-MATE60-256', '{"存储":"256GB"}',  649900, 699900, 500, 1),
(101, 'SKU-MATE60-512', '{"存储":"512GB"}',  699900, 749900, 300, 1),
(102, 'SKU-MI14U-256',  '{"存储":"256GB"}',  599900, 649900, 400, 1),
(103, 'SKU-IP15PM-256', '{"存储":"256GB"}',  899900, 999900, 600, 1),
(103, 'SKU-IP15PM-512', '{"存储":"512GB"}',  999900,1099900, 400, 1),
(111, 'SKU-IPAD-128',   '{"存储":"128GB"}',  799900, 849900, 200, 1),
(111, 'SKU-IPAD-256',   '{"存储":"256GB"}',  949900, 999900, 150, 1),
(121, 'SKU-WATCH-42',   '{"表盘":"42mm"}',   148800, 168800, 300, 1),
(121, 'SKU-WATCH-46',   '{"表盘":"46mm"}',   198800, 218800, 200, 1),
(131, 'SKU-MBA-8',      '{"内存":"8GB"}',    899900, 949900, 200, 1),
(131, 'SKU-MBA-16',     '{"内存":"16GB"}',  1049900,1099900, 100, 1),
(201, 'SKU-FRIDGE-535', '{"型号":"535L"}',   329900, 429900, 100, 1),
(211, 'SKU-RICE-4L',    '{"容量":"4L"}',      39900,  49900, 800, 1),
(212, 'SKU-AC-15',      '{"匹数":"1.5匹"}',  219900, 289900, 150, 1),
(301, 'SKU-TS-M',       '{"尺码":"M"}',        19900,  24900, 1000, 1),
(301, 'SKU-TS-L',       '{"尺码":"L"}',        19900,  24900, 800, 1),
(301, 'SKU-TS-XL',      '{"尺码":"XL"}',       24900,  29900, 500, 1),
(311, 'SKU-SHOE-42',    '{"尺码":"42"}',       89900,  99900, 300, 1),
(311, 'SKU-SHOE-43',    '{"尺码":"43"}',       89900,  99900, 250, 1),
(311, 'SKU-SHOE-44',    '{"尺码":"44"}',      129900, 139900, 200, 1),
(401, 'SKU-MASK-10',    '{"规格":"10片"}',     15900,  19900, 2000, 1),
(501, 'SKU-NUTS-750',   '{"规格":"750g"}',      6900,   8900, 5000, 1)
ON DUPLICATE KEY UPDATE price=VALUES(price);

-- 验证
SELECT '=== 商品分类分布(新增后) ===' AS info;
SELECT s.category_id, c.name, COUNT(*) AS spu_count FROM spu s LEFT JOIN category c ON s.category_id=c.id WHERE s.is_deleted=0 AND s.status=1 GROUP BY s.category_id, c.name ORDER BY s.category_id;
SELECT '=== 一级分类商品数(递归) ===' AS info;
SELECT c1.id, c1.name, COUNT(s.id) AS spu_count FROM category c1 LEFT JOIN spu s ON s.category_id IN (SELECT c2.id FROM category c2 WHERE c2.parent_id=c1.id OR c2.id=c1.id) AND s.is_deleted=0 AND s.status=1 WHERE c1.level=1 AND c1.is_deleted=0 GROUP BY c1.id, c1.name;
