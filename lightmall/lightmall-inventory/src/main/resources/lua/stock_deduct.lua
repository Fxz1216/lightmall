-- ============================================================
-- 库存原子预扣脚本 (stock_deduct.lua)
-- ============================================================
-- 作用: 在 Redis 中原子完成 "判库存 → DECRBY → 写预扣记录",避免并发超卖
--
-- KEYS[1] = lm:product:stock:{skuId}           库存 key
-- KEYS[2] = lm:inventory:reserved:{orderNo}    预扣记录 key
-- ARGV[1] = quantity                            扣减数量
-- ARGV[2] = reservedValue                       预扣记录值(skuId:quantity)
--
-- 返回值:
--   1   = 预扣成功
--  -1   = 库存不足
--  -2   = 库存未预热(key 不存在)
-- ============================================================

local stockKey    = KEYS[1]
local reservedKey = KEYS[2]
local qty         = tonumber(ARGV[1])
local reservedValue = ARGV[2]

-- 读取当前库存(nil 表示尚未预热)
local stock = redis.call('GET', stockKey)
if not stock then
    return -2
end

-- 库存不足
if tonumber(stock) < qty then
    return -1
end

-- 原子扣减 + 写预扣记录(30 分钟自动过期,超时未确认则预扣失效)
redis.call('DECRBY', stockKey, qty)
redis.call('SET', reservedKey, reservedValue, 'EX', 1800)

return 1
