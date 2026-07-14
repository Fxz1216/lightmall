<#
.SYNOPSIS
    LightMall Full Stack One-Click Startup Script (PowerShell)
.DESCRIPTION
    Double-click or run in PowerShell to start all services.
    MySQL/Redis 使用本地服务，Nacos/Sentinel 用 Docker。
.NOTES
    Prerequisites: Docker Desktop / JDK 17 / Maven / Node.js installed
    IDEA 中直接右键运行或在 Terminal 执行: .\start.ps1
#>

$ErrorActionPreference = 'Continue'
$baseDir = Split-Path -Parent $MyInvocation.MyCommand.Definition
cd $baseDir

New-Item -ItemType Directory -Path "logs" -Force | Out-Null

# Helper: check if a port is already listening
function Test-Port($port) {
    try {
        $tcp = New-Object Net.Sockets.TcpClient
        $tcp.Connect('127.0.0.1', $port)
        $tcp.Close()
        return $true
    } catch { return $false }
}

Write-Host "============================================================" -ForegroundColor Cyan
Write-Host "  LightMall Full Stack One-Click Startup" -ForegroundColor Cyan
Write-Host "============================================================" -ForegroundColor Cyan

# ==================== Step 1: Check Docker ====================
Write-Host ""
Write-Host "[1/6] Checking Docker..." -ForegroundColor Yellow
try {
    docker ps 2>&1 | Out-Null
    if ($LASTEXITCODE -eq 0) {
        Write-Host "[OK] Docker is running" -ForegroundColor Green
    } else {
        Write-Host "[ERROR] Docker is not running! Please start Docker Desktop first" -ForegroundColor Red
        Read-Host "Press Enter to exit"
        exit 1
    }
} catch {
    Write-Host "[ERROR] Docker is not installed!" -ForegroundColor Red
    Read-Host "Press Enter to exit"
    exit 1
}

# ==================== Step 2: Middleware ====================
Write-Host ""
Write-Host "[2/6] Checking middleware..." -ForegroundColor Yellow

# MySQL (local Windows service, port 3306)
if (Test-Port 3306) {
    Write-Host "[OK] MySQL (local) is ready" -ForegroundColor Green
} else {
    Write-Host "[ERROR] MySQL port 3306 not reachable! Please start MySQL first." -ForegroundColor Red
    Read-Host "Press Enter to exit"
    exit 1
}

# Redis (local Windows service, port 6379)
if (Test-Port 6379) {
    Write-Host "[OK] Redis (local) is ready" -ForegroundColor Green
} else {
    Write-Host "[ERROR] Redis port 6379 not reachable! Please start Redis first." -ForegroundColor Red
    Read-Host "Press Enter to exit"
    exit 1
}

# Nacos (Docker)
if (Test-Port 8848) {
    Write-Host "[OK] Nacos is already running" -ForegroundColor Green
} else {
    Write-Host "[...] Starting Nacos (Docker)..." -ForegroundColor Yellow
    docker compose up -d nacos 2>&1 | Out-Null
    $count = 0
    while (-not (Test-Port 8848)) {
        Start-Sleep -Seconds 5
        $count++
        if ($count -ge 20) {
            Write-Host "[ERROR] Nacos startup timeout!" -ForegroundColor Red
            Read-Host "Press Enter to exit"
            exit 1
        }
        Write-Host "[Waiting] Nacos ($count/20)..." -ForegroundColor Gray
    }
    Write-Host "[OK] Nacos is ready" -ForegroundColor Green
}

# Sentinel (Docker)
if (Test-Port 8858) {
    Write-Host "[OK] Sentinel is already running" -ForegroundColor Green
} else {
    Write-Host "[...] Starting Sentinel (Docker)..." -ForegroundColor Yellow
    docker compose up -d sentinel-dashboard 2>&1 | Out-Null
    $count = 0
    while (-not (Test-Port 8858)) {
        Start-Sleep -Seconds 3
        $count++
        if ($count -ge 20) {
            Write-Host "[ERROR] Sentinel startup timeout!" -ForegroundColor Red
            Read-Host "Press Enter to exit"
            exit 1
        }
        Write-Host "[Waiting] Sentinel ($count/20)..." -ForegroundColor Gray
    }
    Write-Host "[OK] Sentinel is ready" -ForegroundColor Green
}

# ==================== Step 3: Start Backend Services ====================
Write-Host ""
Write-Host "[3/6] Starting backend services..." -ForegroundColor Yellow

# Clear old logs
Get-ChildItem "$baseDir\logs\lightmall-*.log" -ErrorAction SilentlyContinue | Remove-Item -Force

$services = @(
    @{ Name = "user";      Module = "lightmall-user";      Port = 8081; Delay = 25 }
    @{ Name = "product";   Module = "lightmall-product";   Port = 8082; Delay = 25 }
    @{ Name = "coupon";    Module = "lightmall-coupon";    Port = 8085; Delay = 20 }
    @{ Name = "inventory"; Module = "lightmall-inventory"; Port = 8087; Delay = 20 }
    @{ Name = "payment";   Module = "lightmall-payment";   Port = 8084; Delay = 18 }
    @{ Name = "seckill";   Module = "lightmall-seckill";   Port = 8086; Delay = 18 }
    @{ Name = "order";     Module = "lightmall-order";     Port = 8083; Delay = 20 }
    @{ Name = "gateway";   Module = "lightmall-gateway";   Port = 8080; Delay = 15 }
)

$index = 1
foreach ($svc in $services) {
    if (Test-Port $svc.Port) {
        Write-Host "[$index/8] $($svc.Name) :$($svc.Port) [SKIP - already running]" -ForegroundColor Gray
    } else {
        Write-Host "[$index/8] $($svc.Name) :$($svc.Port)" -ForegroundColor Yellow
        Start-Process -FilePath "powershell.exe" -ArgumentList "-Command", `
            "cd '$baseDir'; mvn -pl $($svc.Module) spring-boot:run -q 2>&1 | Out-File -Encoding utf8 'logs\$($svc.Module).log'"
        Start-Sleep -Seconds $svc.Delay
    }
    $index++
}

Write-Host "[OK] Backend services started" -ForegroundColor Green

# ==================== Step 4: Start Frontend ====================
Write-Host ""
Write-Host "[4/6] Starting frontend..." -ForegroundColor Yellow

$frontends = @(
    @{ Name = "Web-C";     Dir = "lightmall-web";       Port = 5173; Delay = 8 }
    @{ Name = "Web-Shop";  Dir = "lightmall-shop-web";  Port = 5174; Delay = 8 }
    @{ Name = "Web-Admin"; Dir = "lightmall-admin-web"; Port = 5175; Delay = 0 }
)

$index = 1
foreach ($fe in $frontends) {
    if (Test-Port $fe.Port) {
        Write-Host "[$index/3] $($fe.Name) :$($fe.Port) [SKIP - already running]" -ForegroundColor Gray
    } else {
        Write-Host "[$index/3] $($fe.Name) :$($fe.Port)" -ForegroundColor Yellow
        Start-Process -FilePath "npm" -ArgumentList "run", "dev" -WorkingDirectory "$baseDir\$($fe.Dir)"
        if ($fe.Delay -gt 0) { Start-Sleep -Seconds $fe.Delay }
    }
    $index++
}

Write-Host "[OK] Frontend started" -ForegroundColor Green

# ==================== Step 5: Wait & Verify ====================
Write-Host ""
Write-Host "[5/6] Waiting for services to be ready..." -ForegroundColor Yellow

# Wait for gateway (max 120s)
$count = 0
while (-not (Test-Port 8080)) {
    Start-Sleep -Seconds 5
    $count++
    if ($count -ge 24) { break }
    Write-Host "[Waiting] Gateway ($count/24)..." -ForegroundColor Gray
}

# Quick API test
Write-Host "[Checking] Gateway API..." -ForegroundColor Gray
try {
    $resp = Invoke-WebRequest -Uri "http://localhost:8080/api/v1/product/search?page=1&size=1" -UseBasicParsing -TimeoutSec 10
    if ($resp.StatusCode -eq 200) { Write-Host "[OK] Gateway is working (HTTP 200)" -ForegroundColor Green }
    else { Write-Host "[WARN] Gateway returned HTTP $($resp.StatusCode)" -ForegroundColor Yellow }
} catch {
    Write-Host "[WARN] Gateway may still be starting" -ForegroundColor Yellow
}

Write-Host "[Checking] Web-C..." -ForegroundColor Gray
if (Test-Port 5173) {
    Write-Host "[OK] Web-C is running" -ForegroundColor Green
} else {
    Write-Host "[WARN] Web-C may still be starting" -ForegroundColor Yellow
}

# ==================== Done ====================
Write-Host ""
Write-Host "============================================================" -ForegroundColor Green
Write-Host "  Startup complete!" -ForegroundColor Green
Write-Host ""
Write-Host "    C端商城:    http://localhost:5173" -ForegroundColor White
Write-Host "    B端商家:    http://localhost:5174" -ForegroundColor White
Write-Host "    运营后台:    http://localhost:5175" -ForegroundColor White
Write-Host "    网关API:     http://localhost:8080/api/v1" -ForegroundColor White
Write-Host "    Nacos:       http://localhost:8848/nacos" -ForegroundColor White
Write-Host "    Sentinel:    http://localhost:8858" -ForegroundColor White
Write-Host ""
Write-Host "  Test accounts:" -ForegroundColor White
Write-Host "    C端/B端:    13800138001 / Abc@123456" -ForegroundColor White
Write-Host "    后台:       admin / Abc@123456" -ForegroundColor White
Write-Host ""
Write-Host "  Stop: .\stop.ps1" -ForegroundColor Gray
Write-Host "============================================================" -ForegroundColor Green

Read-Host "Press Enter to exit"
