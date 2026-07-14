# 1. 批量插入198个用户到数据库（用已有密码哈希）
Write-Host "[1/3] Inserting test users into database..." -ForegroundColor Yellow

$hash = '$2b$10$hGZcT.4BeMMw5fz9Kj6VmeTIj2O65P3lIvtxSz7G2OWg68I2yT8H6'

# 基于已有数据 (id=1,2,3 phone=13800138001,13800138999,13800001111)，插入 phone 4-200 不同号码
$sql = ""
for ($i = 2; $i -le 200; $i++) {
    $phoneNum = 13800000000 + $i
    $phone = "1380000{0:D4}" -f $i
    $sql += "INSERT IGNORE INTO user (nickname, phone, password, status) VALUES ('testuser$i', '$phone', '$hash', 1);`n"
}

$sql | mysql -u root -p123456 lightmall 2>$null
Write-Host "  Done." -ForegroundColor Green

# 2. 统计总用户数
$count = (mysql -u root -p123456 -e "USE lightmall; SELECT COUNT(*) FROM user WHERE status=1;" 2>$null | Select-Object -Skip 1).Trim()
Write-Host "[2/3] Total active users: $count" -ForegroundColor Cyan

# 3. 批量调用登录接口获取token，生成users.csv
Write-Host "[3/3] Calling login API to get tokens..." -ForegroundColor Yellow

$output = "userId,token"
$success = 0
$fail = 0

# 获取所有用户的id和phone
$users = mysql -u root -p123456 -N -e "USE lightmall; SELECT id, phone FROM user WHERE status=1 ORDER BY id;" 2>$null

$maxUsers = 200
$count = 0

foreach ($line in $users) {
    if ($count -ge $maxUsers) { break }
    $parts = $line -split "\s+", 2
    if ($parts.Count -lt 2) { continue }
    $uid = $parts[0].Trim()
    $phone = $parts[1].Trim()

    $body = @{phone=$phone; password="Abc@123456"} | ConvertTo-Json -Compress
    try {
        $resp = Invoke-RestMethod -Uri "http://localhost:8080/api/v1/user/login/password" `
            -Method Post -Body $body -ContentType "application/json" -TimeoutSec 10
        if ($resp.data.accessToken) {
            $output += "`n$($resp.data.userInfo.userId),$($resp.data.accessToken)"
            $count++
            $success++
            if ($count % 20 -eq 0) {
                Write-Host "  Progress: $count / $maxUsers" -ForegroundColor Gray
            }
        }
    } catch {
        $fail++
        Write-Host "  FAIL: $phone" -ForegroundColor Red
    }
}

$output | Out-File -FilePath "users.csv" -Encoding utf8 -NoNewline
Write-Host "  Done. Success: $success, Failed: $fail" -ForegroundColor Green
Write-Host "users.csv generated at: $(Get-Location)\users.csv" -ForegroundColor Green
