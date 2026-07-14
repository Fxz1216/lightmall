@echo off
chcp 65001 >nul
echo ============================================================
echo  LightMall 中间件启动脚本
echo  - Nacos 2.3.2   : http://localhost:8848/nacos  (nacos/nacos)
echo  - Sentinel 1.8.8: http://localhost:8858        (sentinel/sentinel)
echo ============================================================
cd /d "%~dp0\.."
docker compose up -d
echo.
echo 等待 Nacos 健康检查(约30秒)...
timeout /t 35 /nobreak >nul
docker compose ps
echo.
echo 访问地址:
echo   Nacos    : http://localhost:8848/nacos
echo   Sentinel : http://localhost:8858
pause
