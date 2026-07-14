@echo off
chcp 65001 >nul
echo 正在停止 LightMall 中间件...
cd /d "%~dp0\.."
docker compose down
echo 已停止
pause
