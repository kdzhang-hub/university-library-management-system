# 高校图书借阅管理系统

![Java 17](https://img.shields.io/badge/Java-17-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot 3](https://img.shields.io/badge/Spring%20Boot-3.3-6DB33F?logo=springboot&logoColor=white)
![Vue 3](https://img.shields.io/badge/Vue-3-42B883?logo=vuedotjs&logoColor=white)
![MySQL 8](https://img.shields.io/badge/MySQL-8-4479A1?logo=mysql&logoColor=white)
![License MIT](https://img.shields.io/badge/License-MIT-blue.svg)

一个面向高校图书馆的前后端分离管理系统，覆盖馆藏、读者、借还书、续借、罚款、统计、RBAC 权限和操作审计。项目重点展示事务一致性、后端权限控制、数据库约束和可重复构建，而不只是页面演示。

## 项目背景

传统课程设计常停留在静态页面或单表增删改查。本项目以高校图书馆的真实业务边界为背景，解决馆藏与可借数量一致性、读者资格校验、逾期罚款、角色权限隔离和操作可追溯等问题，可用于课程设计、后端业务实践和面试项目展示。

## 项目亮点

- 借书、还书、续借使用事务、行锁和影响行数校验，避免并发下库存失真。
- 读者、管理员的数据访问范围由后端强制约束，前端菜单权限仅作为交互辅助。
- JWT 只保存在 HttpOnly Cookie，配合 CSRF、防暴力登录、账户锁定和首次登录强制改密。
- 数据库包含外键、唯一索引、CHECK、触发器和事务型存储过程，并拆分结构、种子与演示数据。
- 前后端均可重复构建，提供 CI、Dependabot、Docker Compose、测试和完整接口文档。

## 核心功能

- 图书、出版社、分类、馆藏位置和读者类型维护。
- 读者办证、挂失、解挂、注销和个人资料管理。
- 借书、还书、续借、库存联动和逾期罚款。
- 库存、借阅、类别、读者和单位统计，支持 Excel 导出。
- 用户、角色、权限、系统参数和操作日志管理。
- JWT HttpOnly Cookie、CSRF 防护、验证码、登录限流和账户锁定。

## 技术架构

```mermaid
flowchart LR
  B[Vue 3 / Element Plus] -->|HTTPS + HttpOnly Cookie + CSRF| A[Spring Boot REST API]
  A --> S[Spring Security / RBAC]
  A --> M[Service / Transaction]
  M --> P[MyBatis-Plus]
  P --> D[(MySQL 8)]
```

后端使用 Java 17、Spring Boot 3.3.5、Spring Security、JWT、MyBatis-Plus、MySQL、Knife4j 和 Apache POI。前端使用 Vue 3、Pinia、Vue Router、Axios、Element Plus、Vite、ESLint、Prettier 和 Node.js 测试工具。

### 核心业务流程

```mermaid
flowchart LR
  L[管理员登录] --> R[校验读者状态与有效期]
  R --> F{是否逾期或欠费}
  F -->|是| X[拒绝借书并提示原因]
  F -->|否| B[锁定馆藏并创建借阅记录]
  B --> S[可借库存减一]
  S --> T{归还是否逾期}
  T -->|否| U[更新归还记录并恢复库存]
  T -->|是| P[生成罚款记录]
  P --> U
```

## 项目结构

```text
.
├─ .github/                  GitHub Actions 与 Dependabot
├─ backend/                  Spring Boot 后端
│  ├─ .mvn/、mvnw*           固定版本 Maven Wrapper
│  ├─ src/main/java          controller/service/mapper/entity/security
│  └─ src/test/java          业务服务单元测试
├─ frontend/                 Vue 3 前端
│  ├─ src/api                Axios 接口封装
│  ├─ src/router             路由与前端菜单权限
│  ├─ src/store              Cookie 会话对应的内存状态
│  └─ src/views              业务页面
├─ database/
│  ├─ schema.sql             数据库结构、约束、触发器、存储过程
│  ├─ seed.sql               基础配置、演示账号和基础馆藏
│  ├─ demo.sql               可选历史业务演示数据
│  ├─ examples.sql           查询与存储过程调用示例
│  ├─ reset-database.sql     显式危险操作：删除整个演示库
│  └─ migrations/            旧版本升级参考脚本
├─ docs/api.md               完整接口清单、权限和错误码
├─ docs/api-examples.md      API 请求示例
├─ docker-compose.yml        MySQL、后端、前端一键编排
├─ .env.example              环境变量模板
└─ LICENSE                   MIT License
```

## 环境要求

| 软件 | 版本 |
| --- | --- |
| JDK | 17 |
| Node.js | 20 LTS 或更高 |
| MySQL | 8.0.16 或更高 |
| Git | 2.30 或更高 |
| 操作系统 | Windows 10/11、macOS 12+、主流 Linux 发行版 |
| Docker（可选） | Docker Engine 24+ / Docker Desktop 4+ |

Maven 无需单独安装，仓库已经包含 Maven Wrapper。

## 快速开始

### 1. 克隆仓库

```bash
git clone <repository-url>
cd university-library-management-system
```

### 2. 初始化 MySQL

推荐为应用创建独立本地账号，不要直接使用 root：

```sql
CREATE USER 'library_app'@'localhost' IDENTIFIED BY '请替换为强密码';
GRANT ALL PRIVILEGES ON university_library.* TO 'library_app'@'localhost';
FLUSH PRIVILEGES;
```

按以下顺序执行，顺序不可颠倒：

```bash
mysql -u root -p < database/schema.sql
mysql -u root -p < database/seed.sql
# 可选，只能在全新演示库执行一次
mysql -u root -p < database/demo.sql
```

`schema.sql` 不会删除已有数据库。只有显式执行 `reset-database.sql` 才会永久删除整个演示库。旧版本数据库升级时，请按版本号顺序执行 `database/migrations/` 中尚未执行的脚本；全新数据库不要重复执行 migration。

### 3. 配置环境变量

`.env.example` 是变量清单，Spring Boot 不会自动读取 `.env`。请在 IDE 运行配置或当前终端中设置：

PowerShell：

```powershell
$env:DB_USERNAME='library_app'
$env:DB_PASSWORD='你的数据库强密码'
$env:JWT_SECRET='至少32字符的随机密钥，生产环境建议48字符以上'
$env:COOKIE_SECURE='false'
$env:API_DOCS_ENABLED='true'
```

Linux/macOS：

```bash
export DB_USERNAME=library_app
export DB_PASSWORD='你的数据库强密码'
export JWT_SECRET="$(openssl rand -base64 48)"
export COOKIE_SECURE=false
export API_DOCS_ENABLED=true
```

生产环境必须使用 HTTPS，并设置 `COOKIE_SECURE=true`。允许的前端来源可通过逗号分隔的 `CORS_ALLOWED_ORIGINS` 配置。

### 4. 启动后端

```bash
cd backend
./mvnw test
./mvnw spring-boot:run
```

Windows：

```powershell
cd backend
.\mvnw.cmd test
.\mvnw.cmd spring-boot:run
```

后端地址：`http://localhost:8080`。开发环境 API 文档：`http://localhost:8080/doc.html`。

### 5. 启动前端

```bash
cd frontend
npm ci
npm run dev
```

浏览器访问 `http://localhost:5173`。开发代理会把 `/api` 转发到 `VITE_PROXY_TARGET`，默认是 `http://localhost:8080`。前端端口可用 `VITE_DEV_PORT` 修改，后端端口可用 `SERVER_PORT` 修改。

### Docker Compose 启动（可选）

```bash
cp .env.docker.example .env.docker
# 修改 .env.docker 中的数据库密码和 JWT_SECRET
# Linux/macOS
set -a && source .env.docker && set +a
docker compose up --build
```

PowerShell：

```powershell
Get-Content .env.docker | ForEach-Object {
  if ($_ -match '^([^#=]+)=(.*)$') { Set-Item -Path "Env:$($matches[1])" -Value $matches[2] }
}
docker compose up --build
```

首次启动会自动执行 `schema.sql` 和 `seed.sql`。访问前端 `http://localhost:5173`，接口文档位于 `http://localhost:8080/doc.html`。Docker 数据保存在 `mysql-data` volume；如需重新初始化，请先备份后再删除该 volume。

## 演示账号

以下账号仅用于本地演示，来源于 `database/seed.sql`：

| 用户名 | 初始密码 | 角色 |
| --- | --- | --- |
| zkd1 | `pass123` | 系统管理员 |
| zkd2 | `pass123` | 图书管理员 |
| zkd3 | `pass123` | 读者 |
| zkd4 | `pass123` | 读者 |

首次登录会将 SQL 中的 SHA-256 兼容密码升级为 BCrypt。以上密码刻意设计为便于本地演示记忆，并已满足项目的 12 位密码策略；任何公开部署都必须删除演示账号或立即修改密码。管理员在“用户管理”中重置密码时，后端会生成 16 位随机临时密码，被重置用户首次登录后必须先修改密码。

数据库中的姓名、手机号和身份证号全部为规则化虚构测试数据，不对应真实个人。

## 安全设计

- JWT 只存储在 `HttpOnly` Cookie 中，不进入响应 JSON，也不写入 Web Storage。
- 修改类请求通过验证码和限流保护；JWT 存储在 HttpOnly Cookie 中。
- 所有非公开接口默认要求认证，业务权限由后端 `@PreAuthorize` 决定。
- 数据库账号、密码和 JWT 密钥没有代码内默认值，缺失时应用拒绝启动。
- Mapper 使用参数绑定；关键借还书流程使用事务、行锁和影响行数检查。
- 登录、注册包含验证码和按 IP 限流，密码使用 BCrypt。

更多安全报告方式见 [SECURITY.md](SECURITY.md)。

## 数据库说明

数据库包含 15 张业务与关联表、外键、唯一索引、CHECK 约束、3 个触发器和 5 个事务型存储过程。图书—出版社、图书—类别均采用多对多关联表。

Web 主流程使用 `Controller → Service → Mapper → MySQL`；存储过程用于课程设计展示和独立数据库调用，不与 Web Service 重复执行。

## 测试与质量检查

```bash
# 后端：61 项服务与安全测试
cd backend
./mvnw test

# 前端
cd frontend
npm ci
npm run lint
npm test
npm run build
npm audit --audit-level=high
```

GitHub Actions 会在 push 和 pull request 上执行同样的检查，并使用 Trivy 阻止存在 HIGH/CRITICAL 已知漏洞的依赖进入主分支；Dependabot 每周检查 Maven、npm 和 Actions 依赖。

## API 与认证

统一响应格式：

```json
{
  "code": 200,
  "message": "success",
  "data": {}
}
```

前端先访问 `GET /api/auth/csrf` 获取 CSRF Cookie，再登录。成功登录后浏览器自动携带 HttpOnly 会话 Cookie。完整接口、权限和错误码见 [docs/api.md](docs/api.md)，调用示例见 [docs/api-examples.md](docs/api-examples.md)。

## 常见问题

### 后端提示缺少环境变量

确认当前启动进程中存在 `DB_USERNAME`、`DB_PASSWORD` 和至少 32 字符的 `JWT_SECRET`。仅创建 `.env` 文件不会自动生效。

### 页面可以打开但请求失败

确认后端监听 8080、前端监听 5173，并检查浏览器 Network 中的 HTTP 状态。401 表示会话失效，403 表示权限或 CSRF 校验失败。

### 修改端口后出现跨域错误

同步设置 `CORS_ALLOWED_ORIGINS`。生产环境应让前后端位于同一 HTTPS 站点，或明确列出可信来源，禁止使用 `*` 配合凭证。

### Workbench 中看不到更新

确认 Workbench 和后端连接的是同一个 MySQL 实例及 `university_library` schema。图书删除是逻辑剔旧，应检查 `book_status`，不是等待记录消失。

### demo.sql 无法重复执行

该脚本包含固定主键，只能在新执行 `schema.sql` 和 `seed.sql` 后执行一次。重置会删除全部数据，请先备份。

### npm ci 安装失败

确认 Node.js 版本不低于 20，并保留仓库中的 `package-lock.json`。不要混用 npm、pnpm 和 yarn。网络受限时可临时设置可信 npm 镜像，但不要把个人代理地址或认证 Token 写入仓库。

### 端口被占用

通过 `SERVER_PORT`、`VITE_DEV_PORT`、`VITE_PROXY_TARGET` 修改本地端口；Docker 模式使用 `BACKEND_PORT`、`FRONTEND_PORT` 和 `MYSQL_PORT`。修改后同步更新 `CORS_ALLOWED_ORIGINS`。

## 推荐演示流程

1. 使用系统管理员账号查看用户、角色、系统参数和操作日志。
2. 使用图书管理员账号新增馆藏与读者，完成借书、续借、还书和罚款收缴。
3. 观察借还书前后的可借库存变化，验证事务一致性。
4. 使用读者账号查看个人借阅和罚款，验证数据范围隔离。
5. 查看统计分析并导出 Excel，最后检查审计日志。

## 我在项目中完成的工作

- 设计 15 张业务与关联表、约束、索引、触发器、存储过程和初始化脚本。
- 完成 Spring Boot 分层架构、REST API、统一异常、参数校验、事务与并发控制。
- 完成 Vue 3 管理端、读者端、路由权限、会话恢复和统计导出交互。
- 完成 RBAC、HttpOnly Cookie、验证码、限流、账户锁定和安全密码重置。
- 完成单元测试、代码检查、CI、依赖更新、Docker 编排和开源文档。

## 后续优化方向

- 使用 Redis 存储验证码、限流状态和 Token 黑名单，支持多实例部署。
- 增加 Testcontainers 数据库集成测试和 Playwright 浏览器端到端测试。
- 增加预约、消息通知、批量导入和馆藏条码功能。
- 增加可观测性、性能压测和生产级 HTTPS 反向代理示例。

## 贡献与版本

- 贡献说明：[CONTRIBUTING.md](CONTRIBUTING.md)
- 版本记录：[CHANGELOG.md](CHANGELOG.md)
- v1.0.0 发布说明：[docs/releases/v1.0.0.md](docs/releases/v1.0.0.md)
- 行为准则：[CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md)

## 开源协议与第三方资源

本项目使用 [MIT License](LICENSE)。Copyright © 2026 University Library Management System Contributors。

项目界面基于 Element Plus，依赖通过 Maven Central 和 npm 分发，各依赖继续适用其自身许可证。仓库未包含来源不明的商业图片、字体或模板文件。