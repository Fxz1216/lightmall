@echo off
cd /d "%~dp0"
title LightMall - Reset Seckill Stock

echo ===================================
echo  Reset Seckill Test Data
echo ===================================

echo.
echo [1/3] Cleaning MySQL seckill test data...
mysql -u root -p123456 lightmall -e "DELETE FROM seckill_order_task; DELETE FROM t_order WHERE create_time > '2026-07-02'; DELETE FROM t_order_item WHERE create_time > '2026-07-02';" 2>nul
echo [OK] MySQL cleaned

echo.
echo [2/3] Flushing Redis seckill keys... 
REM 用 redis-cli 清除（如果装了的话），或者用 PowerShell 脚本
powershell -Command "& { $client = [StackExchange.Redis.ConnectionMultiplexer]::Connect('localhost:6379'); $server = $client.GetServer('localhost', 6379); $keys = $server.Keys(pattern:'lightmall:seckill:*'); foreach($k in $keys) { $client.GetDatabase().KeyDelete($k) }; $client.Close(); Write-Host '[OK] Redis keys cleared' }" 2>nul
if %errorlevel% neq 0 (
    echo [WARN] Could not clear Redis via script. 
    echo        Run manually: redis-cli KEYS "lightmall:seckill:*" ^| xargs redis-cli DEL
    echo        Or restart the seckill service after clearing.
)

echo.
echo [3/3] Restart seckill service to re-warmup...
echo The seckill service will auto-warmup on restart (or every 5 minutes)
echo If seckill is running, the scheduled warmup (every 5 min) will pick up new stock.
echo.
echo ===================================
echo  Done! Ready for next test.
echo ===================================
pause
