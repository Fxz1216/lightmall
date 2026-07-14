-- 秒杀测试数据
USE lightmall;

-- 秒杀场次(进行中)
INSERT INTO `seckill_session` (`id`, `name`, `start_time`, `end_time`, `status`) VALUES
(1, '限时秒杀专场', '2026-06-27 00:00:00', '2026-06-30 23:59:59', 1)
ON DUPLICATE KEY UPDATE name=VALUES(name);

-- 秒杀商品(用已存在的 SKU)
INSERT INTO `seckill_product` (`id`, `session_id`, `sku_id`, `spu_id`, `seckill_price`, `seckill_stock`, `limit_per_user`, `status`) VALUES
(1, 1, 101, 101,  599900, 50, 1, 1),
(2, 1, 211, 211,   29900, 100, 2, 1),
(3, 1, 301, 301,    9900, 200, 1, 1)
ON DUPLICATE KEY UPDATE seckill_stock=VALUES(seckill_stock);

SELECT id, session_id, sku_id, spu_id, seckill_price, seckill_stock, limit_per_user, status FROM seckill_product WHERE is_deleted=0;
