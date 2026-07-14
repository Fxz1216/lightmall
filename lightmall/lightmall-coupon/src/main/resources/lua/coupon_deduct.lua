-- ============================================================
-- 优惠券库存原子扣减脚本
-- KEYS[1] = lm:coupon:stock:{templateId}  库存 key
-- 返回值:
--   -2 : 库存 key 不存在(未预热,模板不可领取)
--   -1 : 库存不足(剩余 <= 0)
--    1 : 扣减成功
-- ============================================================
local stockKey = KEYS[1]
local stock = redis.call('GET', stockKey)
if not stock then return -2 end          -- key 不存在(未预热)
if tonumber(stock) <= 0 then return -1 end  -- 库存不足
redis.call('DECR', stockKey)
return 1                                  -- 扣减成功
