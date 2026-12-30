# 拾光 · 校园失物招领系统

基于**图像特征与时空信息融合**的校园失物招领平台，Web 端 + 微信小程序 / H5 双端运行。覆盖失物发布、拾得登记、分类检索、双向智能匹配、私密线索验证、认领审核、交付预约、交接确认、私信通知、举报与争议处理。

- 仓库：<https://github.com/IfYouSeeMeVme50/campus-lost-found>
- 开发进度：网站 `/progress` 页面，或直接查看 [进度看板](docs/进度看板.md)
- 项目管理：[项目计划书](docs/项目计划.md) · [技术方案](docs/技术方案.md)
- 本地新对话接手：[开发交接](docs/开发交接.md) · [新对话提示词](docs/新对话提示词.md)

## 当前进度（功能数据更新于 2026-12-30，交接文档更新于 2026-12-30）

**总体完成度 77%**（模块加权 76.70%）。2026-12-30 按本人要求恢复功能开发，技术栈仍为本地 Docker Compose + MySQL 8 + `uploads/`，不做公网预览与云数据库。已具备：

- 可运行全栈框架：Spring Boot 3 + MyBatis-Plus + JWT + H2/MySQL
- 19 张数据表（新增 `question_attempts` 验证审计表、`claim_attachments` 认领凭证表）与演示数据（管理员、学生、失物/拾得样本、匹配结果、认领申请）
- 核心 API：认证、物品发布/检索、图像上传、时空筛选、多因素匹配（含 pHash 与颜色直方图）、认领凭证与审核边界、预约交接状态机、私密线索失败锁定、消息通知、举报争议、后台统计
- Web 端：首页数据看板、失物/拾得列表、详情与匹配解释、发布、个人中心（凭证上传/审核预览）、消息、管理后台、进度看板
- 移动端：uni-app（Vue3）认领审核、凭证上传与预览、私密验证、消息通知、预约交接页面，可构建 H5 与微信小程序
- 质量：40 个 JUnit 5 单元测试与 `scripts/e2e-regression.ps1` 40 项 API 端到端回归通过（匹配评分、Haversine、图像特征、问题锁定、认领/预约交接状态机）
- 部署：Docker Compose 本地一键启动（验收环境）、GitHub Actions 构建检查、Windows 一键拉取脚本

## 技术栈

| 层 | 选型 |
|---|---|
| 后端 | Java 17 + Spring Boot 3.4 + MyBatis-Plus + Spring Security + JWT |
| 数据库 | MySQL 8（本地 Docker / 验收）；H2（开发，MySQL 模式） |
| 图片存储 | 本地 `uploads/` 目录 |
| Web | Vue 3 + Vite + TypeScript + Element Plus + ECharts |
| 移动端 | uni-app（Vue3）→ 微信小程序 + H5 |
| 部署 | Docker Compose 本地部署（离线验收）+ GitHub Actions（构建检查） |

## 目录结构

```
campus-lost-found/
├─ backend/            Spring Boot 3 后端（19 表、JWT、匹配算法）
├─ web/                Vue3 学生端 + 管理端 + 进度看板
├─ miniapp/            uni-app 微信小程序 / H5
├─ deploy/             docker-compose.yml
├─ scripts/            pull.ps1 / start.ps1 / pull.sh / e2e-regression.ps1
├─ docs/               项目计划、技术方案、进度看板、学院模板
└─ .github/workflows/  CI 构建检查
```

## 快速开始（开发模式）

### 1. 后端

```bash
cd backend
# 默认 dev 使用 H2 内存库，无需安装数据库
mvn spring-boot:run
# API: http://localhost:8080
# Swagger: http://localhost:8080/swagger-ui.html
```

### 2. Web

```bash
cd web
npm install
npm run dev
# 访问 http://localhost:5173（已配置 /api 代理到 8080）
```

### 3. 小程序 / H5

```bash
cd miniapp
npm install
npm run dev:h5          # H5 预览
npm run build:h5        # 构建 H5
npm run build:mp-weixin # 构建微信小程序，产物 dist/build/mp-weixin
```

微信小程序：用微信开发者工具导入 `miniapp/dist/build/mp-weixin`，关闭“合法域名校验”即可本地调试。

## 演示账号

| 角色 | 用户名 | 密码 |
|---|---|---|
| 管理员 | `admin` | `admin123` |
| 学生（李同学） | `20230001` | `123456` |
| 学生（王同学） | `20230002` | `123456` |

启动时自动初始化 8 个分类、7 个校园地点、2 条失物、2 条拾得、匹配结果、一条待审核认领申请与验证问题。

## Docker 一键部署（验收环境）

```bash
cp .env.example .env
docker compose --env-file .env -f deploy/docker-compose.yml up -d --build
```

> Compose v2 只从 compose 文件所在目录读取 `.env`，因此必须显式 `--env-file .env`，否则 `.env` 中的端口与密码不生效。

| 服务 | 地址 |
|---|---|
| Web（学生端 / 管理端） | <http://localhost:8081> |
| 后端 API / Swagger | <http://localhost:8080/swagger-ui.html> |
| 小程序 H5 | <http://localhost:8082> |
| MySQL（宿主机映射，容器内 3306） | localhost:3307 |

Windows 可直接运行 `scripts/start.ps1`。

## 部署范围说明

- 本系统按学校验收要求采用**本地 Docker Compose 部署**：MySQL 8 + 后端 + Web + H5 四个容器，数据与图片保存在本机（MySQL 卷与 `uploads/`）。
- 不接入云数据库、云对象存储，不做 Render 等公网预览部署（2026-12-23 技术栈收缩决定）；GitHub Actions 仅做构建检查。
- 答辩与验收以本地离线启动为准，无需公网环境。

## 进度更新机制（可视化）

- 唯一数据源：`web/public/progress.json`
- 页面：`/progress`（总体环形图、阶段进度、14 个模块进度条、里程碑、趋势、更新记录）
- 仓库内 Markdown：[docs/进度看板.md](docs/进度看板.md)
- 每轮编程结束由 AI 更新 JSON 与 Markdown，并随代码提交推送；异地 `git pull` 后刷新页面即可看到最新进度。

## 异地协作（本地部署目录）

Windows 本地文件夹：`E:\Users\HGB\Desktop\毕设`（也可换成其他空目录）

```powershell
# 首次：确保目标文件夹为空或不存在（公开仓库，无需登录 GitHub）
git clone https://github.com/IfYouSeeMeVme50/campus-lost-found.git "E:\Users\HGB\Desktop\毕设"
# 后续更新（脚本默认使用仓库所在目录）
powershell -ExecutionPolicy Bypass -File "E:\Users\HGB\Desktop\毕设\scripts\pull.ps1"
```

每次编程结束都会`commit + push`，保证拉取即最新。

## 已知边界

- 校园身份认证为模拟实现（提交 + 管理员审核），不接入真实统一认证。
- 图像匹配已接入 pHash（64 位 DCT）与 27 维 RGB 颜色直方图（0.6/0.4 融合）；权重消融实验尚未完成。
- 小程序演示以 H5 + 微信开发者工具模拟器为主，不做真机联网与域名备案。
- 私信为 REST 轮询，不使用 WebSocket，适配本地部署环境。

## 文档

- [项目计划书](docs/项目计划.md)
- [技术方案](docs/技术方案.md)
- [进度看板](docs/进度看板.md)
- [本地开发交接](docs/开发交接.md)
- [新对话提示词](docs/新对话提示词.md)
- [学院模板与要求](docs/templates/README.md)

> 本仓库为公开仓库：克隆与拉取无需登录，推送仅仓库所有者（及协作者）可操作。不提交 `.env`、数据库密码、JWT 密钥等敏感信息。
