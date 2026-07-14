# LightMall 高并发电商微服务系统

> 长江大学 Web 程序设计课程设计项目

LightMall 是一个基于 Spring Cloud 微服务架构的 B2C 电商平台，涵盖用户、商品、订单、支付、优惠券、秒杀、库存等核心业务模块，采用前后端分离开发，具备高并发处理能力。

---

## 一、技术栈

| 分类 | 技术 | 版本 |
|------|------|------|
| **后端框架** | Spring Boot | 3.2.5 |
| **微服务** | Spring Cloud | 2023.0.1 |
| **注册/配置中心** | Spring Cloud Alibaba / Nacos | 2023.0.1.0 / 2.3.2 |
| **流控熔断** | Sentinel | 1.8.8 |
| **ORM** | MyBatis-Plus | 3.5.5 |
| **数据库** | MySQL | 8.x |
| **缓存** | Redis + Redisson + Caffeine | 7.x / 3.27.2 / 3.1.8 |
| **网关** | Spring Cloud Gateway (WebFlux) | - |
| **认证** | JWT (双 Token: AccessToken + RefreshToken) | - |
| **前端框架** | Vue 3 + TypeScript + Vite | 3.4.x |
| **UI 组件** | Element Plus | 2.x |
| **状态管理** | Pinia | 2.x |
| **JDK** | OpenJDK | 17 |

---

## 二、系统架构

### 微服务划分

| 服务 | 端口 | 模块 | 说明 |
|------|------|------|------|
| gateway | 8080 | lightmall-gateway | API 网关：路由转发、JWT 认证、CORS、限流 |
| user | 8081 | lightmall-user | 用户服务：注册/登录、JWT 双 Token、地址、积分、RBAC 权限 |
| product | 8082 | lightmall-product | 商品服务：SPU/SKU、分类树、搜索、详情多级缓存、Banner/公告、商品审核 |
| order | 8083 | lightmall-order | 订单服务：购物车、下单、取消、状态机、超时自动关闭 |
| payment | 8084 | lightmall-payment | 支付服务：模拟支付、退款 |
| coupon | 8085 | lightmall-coupon | 优惠券服务：券模板、领取、锁定、抵扣计算（Lua 原子操作） |
| seckill | 8086 | lightmall-seckill | 秒杀服务：动态秒杀路径、Lua 预扣库存、Sentinel 限流、异步下单 |
| inventory | 8087 | lightmall-inventory | 库存服务：SKU 库存预扣/确认/回滚（Lua 脚本） |

### 前端工程

| 端 | 目录 | 端口 | 说明 |
|----|------|------|------|
| C 端（用户商城） | lightmall-web | 5173 | 首页、商品搜索/详情、购物车、下单、支付、秒杀、个人中心 |
| B 端（商家管理） | lightmall-shop-web | 5174 | 商品管理（新增/上下架/提交审核）、订单管理、数据看板 |
| 运营后台 | lightmall-admin-web | 5175 | 数据大盘、用户/商家管理、商品审核、活动管理、RBAC、配置中心 |

### 中间件

| 中间件 | 端口 | 用途 |
|--------|------|------|
| Nacos | 8848 | 服务注册 + 配置中心 |
| Sentinel Dashboard | 8858 | 流控/熔断可视化 |
| MySQL | 3306 | 业务数据存储 |
| Redis | 6379 | 缓存 / 分布式锁 / 秒杀库存 / Lua 脚本 |

---

## 三、双击一键启动（最简单）

> **适合 Windows 用户**，双击一个文件即可启动全部服务。

### 3.1 前置条件

- **Docker Desktop**（必须）：用于启动 MySQL/Redis/Nacos/Sentinel
- **JDK 17**（必须）：运行 Java 微服务
- **Maven 3.8+**（必须）：编译构建项目
- **Node.js 18+**（必须）：运行前端

### 3.2 启动

**双击**项目根目录下的 [start.ps1](file:///d:/web/lightmall/start.ps1) 文件即可。

脚本会自动完成以下步骤：

1. ✅ 检查 Docker 是否运行
2. ✅ 启动中间件（MySQL/Redis/Nacos/Sentinel）
3. ✅ 等待中间件就绪（自动检测）
4. ✅ 启动 8 个后端微服务
5. ✅ 启动 3 个前端
6. ✅ 验证服务状态

### 3.3 停止

**双击** [stop.ps1](file:///d:/web/lightmall/stop.ps1) 文件即可停止全部服务。

> **注意**：`.bat` 文件在 PowerShell 中运行会报错，推荐使用 `.ps1` 文件。

---

## 四、Docker 一键部署（推荐）

> **适合不想配置 Java/Maven/Node.js 环境的用户**，只需安装 Docker 即可一键启动全部服务。

### 4.1 前置条件

仅需安装 **Docker**（含 Docker Compose）：

- [Docker Desktop for Windows](https://docs.docker.com/desktop/install/windows-install/)
- [Docker Desktop for Mac](https://docs.docker.com/desktop/install/mac-install/)
- [Docker Engine for Linux](https://docs.docker.com/engine/install/)

### 4.2 一键启动

```bash
cd lightmall

# 构建镜像并启动全部服务(首次约 10-15 分钟,后续启动约 1 分钟)
docker compose up -d --build
```

Docker Compose 会自动完成以下工作：

1. 启动 MySQL 8.0（自动导入 `sql/` 目录下的建表和初始化数据脚本）
2. 启动 Redis 7
3. 启动 Nacos 2.3（服务注册中心）
4. 启动 Sentinel Dashboard（流控可视化）
5. 编译并启动 8 个后端微服务（Gateway / User / Product / Order / Payment / Coupon / Seckill / Inventory）
6. 构建并启动 3 个前端（C 端商城 / B 端商家 / 运营后台）

### 4.3 查看启动状态

```bash
# 查看所有容器状态
docker compose ps

# 查看某服务日志
docker compose logs -f gateway      # 网关日志
docker compose logs -f user         # 用户服务日志
docker compose logs -f product      # 商品服务日志

# 等待全部服务就绪(约 2-3 分钟)
docker compose ps --format "table {{.Name}}\t{{.Status}}"
```

当所有服务状态为 `Up (healthy)` 时，即可访问。

### 4.4 访问地址

| 服务 | 地址 | 账号 |
|------|------|------|
| C 端商城 | http://localhost:5173 | `13800138001` / `Abc@123456` |
| B 端商家 | http://localhost:5174 | `13800138001` / `Abc@123456` |
| 运营后台 | http://localhost:5175 | `admin` / `Abc@123456` |
| API 网关 | http://localhost:8080 | - |
| Nacos 控制台 | http://localhost:8848/nacos | `nacos` / `nacos` |
| Sentinel 控制台 | http://localhost:8858 | `sentinel` / `sentinel` |

### 4.5 停止与清理

```bash
# 停止全部服务(保留数据)
docker compose down

# 停止并清除全部数据(数据库/Redis/Nacos 数据卷)
docker compose down -v

# 重新构建某个服务(修改代码后)
docker compose up -d --build product

# 仅重启某个服务
docker compose restart product
```

### 4.6 常见问题

**Q: 构建很慢怎么办？**
A: 后端首次构建需要下载 Maven 依赖，可配置 Maven 国内镜像加速。在 `Dockerfile.backend` 的 `RUN mvn` 呍令前加 `-Dmaven.repo.url=https://maven.aliyun.com/repository/public`。

**Q: 内存不够怎么办？**
A: 每个 Java 微服务限制 256MB 堆内存，全部服务约需 8GB。可在 `Dockerfile.backend` 中调整 `JAVA_OPTS=-Xmx128m` 进一步降低。

**Q: MySQL 初始化失败？**
A: 确认 `sql/` 目录下的脚本文件名按 `01_`、`02_`、`03_` 顺序排列，MySQL 会按字母序自动执行。

---

## 五、手动部署（开发环境）

> 适合需要修改代码、调试开发的场景。

### 5.1 基础环境

- **JDK 17**（推荐 OpenJDK 17）
- **Maven 3.8+**
- **Node.js 18+** + **npm** 或 **pnpm**
- **MySQL 8.x**（数据库 `lightmall`，用户 `root`，密码 `123456`）
- **Redis 7.x**
- **Docker**（用于启动 Nacos + Sentinel）

### 5.2 启动中间件

#### 方式一：Docker Compose（推荐）

```bash
cd lightmall
docker compose up -d
```

启动后可访问：
- Nacos 控制台：http://localhost:8848/nacos （账号/密码：nacos/nacos）
- Sentinel 控制台：http://localhost:8858 （账号/密码：sentinel/sentinel）

#### 方式二：手动启动 Nacos + Sentinel

如已有 Nacos 和 Sentinel 环境，跳过 Docker，直接使用。

#### 启动 MySQL 与 Redis

确保 MySQL 运行在 `localhost:3306`，Redis 运行在 `localhost:6379`。

### 5.3 初始化数据库

```sql
-- 用 MySQL 客户端执行
CREATE DATABASE IF NOT EXISTS lightmall DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

然后**按顺序**执行 `sql/` 目录下的脚本：

```bash
cd lightmall/sql
mysql -uroot -p123456 lightmall < 01_lightmall_schema.sql
mysql -uroot -p123456 lightmall < 02_lightmall_init_data.sql
mysql -uroot -p123456 lightmall < 02_test_products.sql
mysql -uroot -p123456 lightmall < 03_seckill_test.sql
```

#### SQL 脚本说明

| 顺序 | 文件 | 作用 | 是否必须 |
|------|------|------|----------|
| 1 | `01_lightmall_schema.sql` | 建表脚本：创建全部业务表（user、spu、sku、order、coupon、seckill 等 20+ 张表）及索引 | ✅ 必须 |
| 2 | `02_lightmall_init_data.sql` | 初始化数据：后台管理员账号、商品分类树、Banner 轮播、系统公告、店铺信息、秒杀活动场次 | ✅ 必须 |
| 3 | `02_test_products.sql` | 测试商品数据：5 个 SPU + 对应 SKU（含有效图片 URL），用于首页展示和商品详情 | ⭐ 推荐 |
| 4 | `03_seckill_test.sql` | 秒杀测试数据：3 个秒杀商品（关联 SPU 1001-1003），用于秒杀页面展示和秒杀功能测试 | ⭐ 推荐 |

> **提示**：脚本 3、4 为推荐执行，否则首页和秒杀页面无数据展示。如需从头体验完整流程，建议全部执行。

---

## 六、启动项目

### 6.1 启动后端微服务

#### 方式一：IDEA 终端启动（推荐）

**前提条件**：确保 Docker Desktop 已运行（自动启动 MySQL/Redis/Nacos）。

**操作步骤**：

1. **打开项目**：用 IDEA 打开 `d:\web\lightmall` 目录
2. **等待加载**：IDEA 会自动识别 Maven 多模块项目，等待 Maven 依赖下载完成
3. **打开终端**：点击底部工具栏的 **Terminal**（或按 `Alt+F12`）
4. **运行启动脚本**：在终端中输入

```bash
# 方式一：一键启动全部（推荐）
.\start.bat

# 方式二：仅启动后端微服务
.\start-all.ps1
```

> **说明**：`start.bat` 会自动启动中间件 + 后端 + 前端，`start-all.ps1` 仅启动后端微服务。

#### 方式二：手动逐个启动（调试推荐）

在 IDEA 中右键每个服务的主类，选择"Run"：

| 服务 | 主类文件 | 端口 |
|------|----------|------|
| gateway | `GatewayApplication.java` | 8080 |
| user | `UserApplication.java` | 8081 |
| product | `ProductApplication.java` | 8082 |
| order | `OrderApplication.java` | 8083 |
| payment | `PaymentApplication.java` | 8084 |
| coupon | `CouponApplication.java` | 8085 |
| seckill | `SeckillApplication.java` | 8086 |
| inventory | `InventoryApplication.java` | 8087 |

> **启动顺序**：先启动 Nacos/MySQL/Redis → user/product/coupon/inventory → order/payment/seckill → gateway

#### 方式三：命令行启动

```bash
# 方式一：PowerShell（推荐）
cd lightmall
.\start-all.ps1

# 方式二：CMD
cd lightmall
start-all.bat

# 方式三：手动启动
mvn -pl lightmall-gateway   spring-boot:run -q   # 8080
mvn -pl lightmall-user      spring-boot:run -q   # 8081
mvn -pl lightmall-product   spring-boot:run -q   # 8082
mvn -pl lightmall-order     spring-boot:run -q   # 8083
mvn -pl lightmall-payment   spring-boot:run -q   # 8084
mvn -pl lightmall-coupon    spring-boot:run -q   # 8085
mvn -pl lightmall-seckill   spring-boot:run -q   # 8086
mvn -pl lightmall-inventory spring-boot:run -q   # 8087
```

### 6.2 启动前端

```bash
# C 端商城(5173)
cd lightmall/lightmall-web
npm install
npm run dev

# B 端商家管理(5174)
cd lightmall/lightmall-shop-web
npm install
npm run dev

# 运营后台(5175)
cd lightmall/lightmall-admin-web
npm install
npm run dev
```

### 6.3 访问地址

| 服务 | 地址 |
|------|------|
| C 端商城 | http://localhost:5173 |
| B 端商家管理 | http://localhost:5174 |
| 运营后台 | http://localhost:5175 |
| API 网关 | http://localhost:8080/api/v1 |
| Nacos 控制台 | http://localhost:8848/nacos |
| Sentinel 控制台 | http://localhost:8858 |

---

## 七、测试账号

### C 端用户（商城）

| 手机号 | 密码 | 说明 |
|--------|------|------|
| `13800138001` | `Abc@123456` | 测试用户 |

> 也可通过注册页面自行注册新账号。

### B 端商家

| 手机号 | 密码 | 说明 |
|--------|------|------|
| `13800138001` | `Abc@123456` | 商家账号（使用 C 端用户登录） |

> 商家端使用与 C 端相同的用户登录接口。

### 运营后台

| 用户名 | 密码 | 说明 |
|--------|------|------|
| `admin` | `Abc@123456` | 系统管理员 |

---

## 八、核心功能

### 8.1 用户服务

- 手机号 + 密码登录 / 短信验证码登录
- JWT 双 Token 机制（AccessToken 2h + RefreshToken 7d）
- 用户信息管理、收货地址管理
- 积分系统
- RBAC 权限模型（角色 - 权限）

### 8.2 商品服务

- SPU/SKU 双层商品模型
- 三级分类树
- 商品搜索（按销量/价格排序）
- 商品详情多级缓存（Caffeine 本地缓存 + Redis 分布式缓存）
- Banner 轮播、系统公告
- **商品审核流程**：草稿 → 提交审核 → 后台审核通过(上架)/驳回 → 商家上下架

### 8.3 订单服务

- 购物车（增删改查）
- 下单（库存预扣 + 优惠券抵扣 + 价格计算）
- 订单状态机（待支付 → 已支付 → 已发货 → 已完成 / 已取消）
- 超时自动关闭（定时任务）
- 商家订单管理

### 8.4 支付服务

- 模拟支付（无需真实支付网关）
- 支付状态查询
- 退款申请与处理

### 8.5 优惠券服务

- 优惠券模板管理
- 用户领券（Redis Lua 脚本保证原子性）
- 下单时优惠券锁定 / 确认 / 回滚
- 优惠券抵扣计算

### 8.6 秒杀服务

- 秒杀活动场次管理
- 动态秒杀路径（防刷）
- Redis Lua 脚本预扣库存 + 防重单
- Sentinel 限流保护
- 异步下单（事件驱动 + 事务监听）
- Feign 调用商品服务获取实时 SKU 信息

### 8.7 库存服务

- SKU 库存管理
- 预扣库存（下单时）
- 确认扣减（支付后）
- 回滚库存（取消订单时）
- Redis Lua 脚本保证原子性

### 8.8 API 网关

- 统一路由转发
- JWT 认证（白名单机制）
- 跨域处理（CORS）
- 全局异常处理

---

## 九、项目结构

```
lightmall/
├── lightmall-common/          # 公共模块(工具/配置/异常/Redis/JWT/雪花ID)
├── lightmall-gateway/         # API 网关(8080)
├── lightmall-user/            # 用户服务(8081)
├── lightmall-product/         # 商品服务(8082)
├── lightmall-order/           # 订单服务(8083)
├── lightmall-payment/         # 支付服务(8084)
├── lightmall-coupon/          # 优惠券服务(8085)
├── lightmall-seckill/         # 秒杀服务(8086)
├── lightmall-inventory/       # 库存服务(8087)
├── lightmall-web/             # C 端前端(5173)
├── lightmall-shop-web/        # B 端商家前端(5174)
├── lightmall-admin-web/       # 运营后台前端(5175)
├── sql/                       # 数据库脚本
│   ├── 01_lightmall_schema.sql    # 建表脚本
│   ├── 02_lightmall_init_data.sql # 初始化数据
│   ├── 02_test_products.sql       # 测试商品
│   └── 03_seckill_test.sql        # 秒杀测试数据
├── middleware/                # 中间件启停脚本(Windows)
├── jmeter/                    # JMeter 压测脚本
├── docker-compose.yml         # Nacos + Sentinel 一键部署
├── start-all.bat              # 微服务一键启动(Windows)
└── pom.xml                    # Maven 父工程
```

---

## 十、商品状态流转说明

```
┌──────────┐  提交审核   ┌──────────┐  审核通过   ┌──────────┐
│  草稿(0)  │ ─────────→ │ 待审核(3) │ ─────────→ │  上架(1)  │
└──────────┘            └──────────┘            └──────────┘
     ↑                       │ 下架                  │ 下架
     │ 重新编辑               ↓                       ↓
     │                  ┌──────────┐            ┌──────────┐
     └───────────────── │ 驳回(4)  │            │  下架(2)  │
        重新提交         └──────────┘            └──────────┘
                                               ↑      │
                                               └──────┘
                                               重新上架
```

- **商家操作**：草稿(0)→待审核(3)、驳回(4)→待审核(3)、上架(1)↔下架(2)
- **后台操作**：待审核(3)→上架(1)通过、待审核(3)→驳回(4)
- **后端校验**：非法状态变更返回 400 错误

---

## 十一、压测

项目提供 JMeter 压测脚本，可对秒杀接口进行并发测试：

```bash
cd lightmall/jmeter
# 用 JMeter GUI 打开 seckill_200.jmx
# 或命令行执行:
jmeter -n -t seckill_200.jmx -l result.jtl
```
