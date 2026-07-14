<#
.SYNOPSIS
    LightMall Full Stack One-Click Stop Script (PowerShell)
.DESCRIPTION
    Stop all services and middleware
#>

$ErrorActionPreference = 'Continue'
$baseDir = Split-Path -Parent $MyInvocation.MyCommand.Definition
cd $baseDir

Write-Host "============================================================" -ForegroundColor Cyan
Write-Host "  LightMall Full Stack One-Click Stop" -ForegroundColor Cyan
Write-Host "============================================================" -ForegroundColor Cyan

# Stop middleware
Write-Host ""
Write-Host "[1/2] Stopping Docker middleware..." -ForegroundColor Yellow
docker compose down
Write-Host "[OK] Middleware stopped" -ForegroundColor Green

# Stop Maven processes
Write-Host ""
Write-Host "[2/2] Stopping Java/Node processes..." -ForegroundColor Yellow
Get-Process -Name java -ErrorAction SilentlyContinue | Stop-Process -Force
Get-Process -Name node -ErrorAction SilentlyContinue | Stop-Process -Force
Write-Host "[OK] Java/Node processes stopped" -ForegroundColor Green

Write-Host ""
Write-Host "============================================================" -ForegroundColor Green
Write-Host "  All services stopped" -ForegroundColor Green
Write-Host "============================================================" -ForegroundColor Green

Read-Host "Press Enter to exit"
