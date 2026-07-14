@echo off
cd /d "%~dp0"
title LightMall - One-Click Startup

echo ============================================================
echo  LightMall Full Stack One-Click Startup
echo ============================================================

mkdir logs 2>nul

echo.
echo [1/6] Checking Docker...
docker ps >nul 2>&1
if %errorlevel% neq 0 (
    echo [ERROR] Docker not running! Please start Docker Desktop first
    echo         https://docs.docker.com/desktop/install/windows-install/
    pause
    exit /b 1
)
echo [OK] Docker is running

echo.
echo [2/6] Checking middleware - MySQL / Redis / Nacos / Sentinel ...

powershell -Command "(New-Object Net.Sockets.TcpClient).Connect('127.0.0.1',3306)" >nul 2>&1
if %errorlevel% equ 0 goto mysql_ok
echo [ERROR] MySQL not running! Please start MySQL on port 3306
pause
exit /b 1
:mysql_ok
echo [OK] MySQL localhost:3306 is running

powershell -Command "(New-Object Net.Sockets.TcpClient).Connect('127.0.0.1',6379)" >nul 2>&1
if %errorlevel% equ 0 goto redis_ok
echo [ERROR] Redis not running! Please start Redis on port 6379
pause
exit /b 1
:redis_ok
echo [OK] Redis localhost:6379 is running

powershell -Command "(New-Object Net.Sockets.TcpClient).Connect('127.0.0.1',8848)" >nul 2>&1
if %errorlevel% equ 0 goto nacos_ok
echo [Starting] Nacos via Docker...
docker compose up -d nacos
set /a count=0
:wait_nacos
timeout /t 5 /nobreak >nul
curl -s http://localhost:8848/nacos/v1/console/health/readiness >nul 2>&1
if %errorlevel% equ 0 (
    echo [OK] Nacos ready
    goto check_sentinel
)
set /a count+=1
if %count% geq 20 (
    echo [ERROR] Nacos startup timeout!
    pause
    exit /b 1
)
echo [Waiting] Nacos %count%/20...
goto wait_nacos
:nacos_ok
echo [OK] Nacos localhost:8848 is running

:check_sentinel
powershell -Command "(New-Object Net.Sockets.TcpClient).Connect('127.0.0.1',8858)" >nul 2>&1
if %errorlevel% equ 0 goto sentinel_ok
echo [Starting] Sentinel via Docker...
docker compose up -d sentinel-dashboard
set /a count=0
:wait_sentinel
timeout /t 3 /nobreak >nul
powershell -Command "(New-Object Net.Sockets.TcpClient).Connect('127.0.0.1',8858)" >nul 2>&1
if %errorlevel% equ 0 (
    echo [OK] Sentinel ready
    goto start_backend
)
set /a count+=1
if %count% geq 20 (
    echo [ERROR] Sentinel startup timeout!
    pause
    exit /b 1
)
echo [Waiting] Sentinel %count%/20...
goto wait_sentinel
:sentinel_ok
echo [OK] Sentinel localhost:8858 is running

:start_backend
echo.
echo [3/6] Starting backend services...

echo [1/8] user-service :8081
start "User-8081" /b mvn -pl lightmall-user spring-boot:run -q > logs\user.log 2>&1
timeout /t 28 /nobreak >nul

echo [2/8] product-service :8082
start "Product-8082" /b mvn -pl lightmall-product spring-boot:run -q > logs\product.log 2>&1
timeout /t 28 /nobreak >nul

echo [3/8] coupon-service :8085
start "Coupon-8085" /b mvn -pl lightmall-coupon spring-boot:run -q > logs\coupon.log 2>&1
timeout /t 22 /nobreak >nul

echo [4/8] inventory-service :8087
start "Inventory-8087" /b mvn -pl lightmall-inventory spring-boot:run -q > logs\inventory.log 2>&1
timeout /t 22 /nobreak >nul

echo [5/8] payment-service :8084
start "Payment-8084" /b mvn -pl lightmall-payment spring-boot:run -q > logs\payment.log 2>&1
timeout /t 20 /nobreak >nul

echo [6/8] seckill-service :8086
start "Seckill-8086" /b mvn -pl lightmall-seckill spring-boot:run -q > logs\seckill.log 2>&1
timeout /t 20 /nobreak >nul

echo [7/8] order-service :8083
start "Order-8083" /b mvn -pl lightmall-order spring-boot:run -q > logs\order.log 2>&1
timeout /t 22 /nobreak >nul

echo [8/8] gateway :8080
start "Gateway-8080" /b mvn -pl lightmall-gateway spring-boot:run -q > logs\gateway.log 2>&1
timeout /t 15 /nobreak >nul

echo [OK] Backend started

echo.
echo [4/6] Starting frontend...

echo [1/3] Web-C :5173
start "Web-5173" /b cmd /c "cd /d %~dp0\lightmall-web && npm run dev"
timeout /t 8 /nobreak >nul

echo [2/3] Web-Shop :5174
start "Shop-5174" /b cmd /c "cd /d %~dp0\lightmall-shop-web && npm run dev"
timeout /t 8 /nobreak >nul

echo [3/3] Web-Admin :5175
start "Admin-5175" /b cmd /c "cd /d %~dp0\lightmall-admin-web && npm run dev"

echo [OK] Frontend started

echo.
echo [5/6] Verifying services...
timeout /t 10 /nobreak >nul

echo [Check] Gateway API...
curl -s http://localhost:8080/api/v1/user/info >nul 2>&1
if %errorlevel% equ 0 (
    echo [OK] Gateway OK
) else (
    echo [WARN] Gateway may still be starting...
)

echo [Check] Web-C...
curl -s http://localhost:5173 >nul 2>&1
if %errorlevel% equ 0 (
    echo [OK] Web-C OK
) else (
    echo [WARN] Web-C may still be starting...
)

echo.
echo ============================================================
echo  Startup complete! Access after 15-30s:
echo.
echo    Web-C:      http://localhost:5173
echo    Web-Shop:   http://localhost:5174
echo    Web-Admin:  http://localhost:5175
echo    Gateway:    http://localhost:8080/api/v1
echo    Nacos:      http://localhost:8848/nacos
echo    Sentinel:   http://localhost:8858
echo.
echo  Test accounts:
echo    User/Shop:  13800138001 / Abc@123456
echo    Admin:      admin / Abc@123456
echo.
echo  Stop: Close all popup CMD windows
echo  Stop middleware: docker compose down
echo ============================================================

pause
