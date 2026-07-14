# LightMall 演示前准备脚本
# 用法: powershell -ExecutionPolicy Bypass -File demo_prepare.ps1

Write-Host "====================================" -ForegroundColor Cyan
Write-Host " LightMall 演示环境准备" -ForegroundColor Cyan
Write-Host "====================================" -ForegroundColor Cyan

# ---- 1. 重置 Redis ----
Write-Host "`n[1/4] 重置 Redis 库存..." -ForegroundColor Yellow
try {
    $tcp = New-Object System.Net.Sockets.TcpClient
    $tcp.Connect("127.0.0.1", 6379)
    $w = New-Object System.IO.StreamWriter($tcp.GetStream())
    $r = New-Object System.IO.StreamReader($tcp.GetStream())
    $w.WriteLine("KEYS lightmall:seckill:*")
    $w.Flush()
    Start-Sleep -Milliseconds 100
    $line = $r.ReadLine()
    if ($line -match '^\*(\d+)') {
        $count = [int]$Matches[1]
        for ($i = 0; $i -lt $count; $i++) {
            $r.ReadLine() | Out-Null
            $key = $r.ReadLine()
            $w.WriteLine("DEL $key")
        }
        $w.Flush()
        Start-Sleep -Milliseconds 100
    }
    $w.Close(); $r.Close(); $tcp.Close()
    Write-Host "  [OK] Redis 秒杀 key 已清除" -ForegroundColor Green
} catch {
    Write-Host "  [WARN] Redis 清理失败: $_" -ForegroundColor Yellow
}

# ---- 2. 清理测试订单 ----
Write-Host "`n[2/4] 清理测试订单数据..." -ForegroundColor Yellow
mysql -u root -p123456 lightmall -e "DELETE FROM seckill_order_task" 2>$null
mysql -u root -p123456 lightmall -e "DELETE FROM t_order_item WHERE order_no LIKE 'SK%'" 2>$null
mysql -u root -p123456 lightmall -e "DELETE FROM t_order WHERE order_no LIKE 'SK%'" 2>$null
Write-Host "  [OK] 历史测试数据已清理" -ForegroundColor Green

# ---- 3. 检查服务 ----
Write-Host "`n[3/4] 检查服务状态..." -ForegroundColor Yellow
$ports = @{
    "Gateway:8080" = 8080
    "Seckill:8086" = 8086
    "Redis:6379" = 6379
    "MySQL:3306" = 3306
}
foreach ($name in $ports.Keys) {
    $port = $ports[$name]
    try {
        $t = New-Object System.Net.Sockets.TcpClient
        $t.Connect("127.0.0.1", $port)
        $t.Close()
        Write-Host "  [OK] $name" -ForegroundColor Green
    } catch {
        Write-Host "  [FAIL] $name 未运行!" -ForegroundColor Red
    }
}

# ---- 4. 等待预热 + 生成 users.csv ----
Write-Host "`n[4/4] 等待库存预热 + 生成 token..." -ForegroundColor Yellow
Write-Host "  等待 15 秒让 seckill 定时预热..." -ForegroundColor Gray
Start-Sleep -Seconds 15

Write-Host "  测试登录接口..." -ForegroundColor Gray
$testBody = '{"phone":"13800138001","password":"Abc@123456"}'
try {
    $testResp = Invoke-RestMethod -Uri "http://localhost:8080/api/v1/user/login/password" -Method Post -Body $testBody -ContentType "application/json" -TimeoutSec 10
    if ($testResp.code -eq 200) {
        Write-Host "  [OK] 登录接口正常" -ForegroundColor Green
    } else {
        Write-Host "  [FAIL] 登录返回异常: $($testResp.code)" -ForegroundColor Red
    }
} catch {
    Write-Host "  [FAIL] 登录接口不通! 请先启动服务" -ForegroundColor Red
    Write-Host "====================================" -ForegroundColor Red
    Write-Host " 准备失败，请检查服务是否启动" -ForegroundColor Red
    Write-Host "====================================" -ForegroundColor Red
    return
}

Write-Host "  正在生成 users.csv (200个用户token)..." -ForegroundColor Gray
$output = "userId,token"
$rawUsers = mysql -u root -p123456 -N lightmall -e "SELECT id, phone FROM user WHERE status=1 ORDER BY id LIMIT 200" 2>$null
$cnt = 0
foreach ($line in $rawUsers) {
    $line = $line.Trim()
    if ($line -eq "") { continue }
    $parts = $line -split "\s+"
    if ($parts.Count -lt 2) { continue }
    $phone = $parts[1].Trim()
    $loginBody = '{"phone":"' + $phone + '","password":"Abc@123456"}'
    try {
        $r = Invoke-RestMethod -Uri "http://localhost:8080/api/v1/user/login/password" -Method Post -Body $loginBody -ContentType "application/json" -TimeoutSec 10
        if ($r.data.accessToken) {
            $output += "`n$($r.data.userInfo.userId),$($r.data.accessToken)"
            $cnt++
        }
    } catch {}
}
$output | Out-File -FilePath "d:\web\lightmall\jmeter\users.csv" -Encoding utf8
Write-Host "  [OK] users.csv 已更新, $cnt 个用户" -ForegroundColor Green

Write-Host "`n====================================" -ForegroundColor Cyan
Write-Host " 准备完成! 可以开始演示了" -ForegroundColor Green
Write-Host "====================================" -ForegroundColor Cyan
Write-Host ""
Write-Host "JMeter 命令行测试:"
Write-Host "  D:\jmeter\apache-jmeter-5.6.3\bin\jmeter -n -t seckill_200.jmx -l result.jtl"
Write-Host ""
Write-Host "然后 JMeter GUI File-Open 打开 result.jtl 看结果"
