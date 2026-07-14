-- 秒杀库存原子扣减 Lua 脚本
-- KEYS[1] = lm:seckill:stock:{seckillId}:{skuId}   秒杀库存
-- KEYS[2] = lm:seckill:order:{skuId}:{userId}      用户防重记录
-- ARGV[1] = quantity  购买数量
-- ARGV[2] = ttl        防重记录 TTL(秒)
-- 返回: 1=成功  -1=库存不足  -2=重复下单

local stockKey = KEYS[1]
local orderKey = KEYS[2]
local qty      = tonumber(ARGV[1])
local ttl      = tonumber(ARGV[2])

local stock = redis.call('GET', stockKey)
if not stock then return -3 end                       -- 未预热
if tonumber(stock) < qty then return -1 end           -- 库存不足

if redis.call('EXISTS', orderKey) == 1 then return -2 end  -- 重复下单

redis.call('DECRBY', stockKey, qty)
redis.call('SET', orderKey, qty, 'EX', ttl)
return 1
