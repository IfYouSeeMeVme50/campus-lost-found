# 校园失物招领系统（本科毕业设计）

基于图像特征与时空信息融合的校园失物招领平台。Web 端 + 微信小程序/H5 双端运行，覆盖失物发布、拾得登记、分类检索、智能匹配、双向推荐、私密线索验证、认领审核、交付预约、争议与举报处理等流程。

## 技术栈

| 层 | 选型 |
|---|---|
| 后端 | Python 3.11 + FastAPI + SQLAlchemy 2.0 + Alembic |
| 数据库 | MySQL 8（本地/正式环境）；SQLite（Render 演示环境） |
| Web | Vue 3 + Vite + TypeScript + Element Plus + ECharts |
| 移动端 | uni-app（Vue3 + TypeScript）→ 微信小程序 + H5 |
| 部署 | Docker Compose + Caddy；GitHub Actions |
| 文档 | Swagger/OpenAPI + Mermaid ER 图 |

## 目录结构（规划）

```
campus-lost-found/
├─ backend/            FastAPI + SQLAlchemy + Alembic
├─ web/                Vue3 + Element Plus（学生 Web + 管理端）
├─ miniapp/            uni-app（微信小程序 + H5）
├─ deploy/             docker-compose.yml、Caddyfile、备份脚本
├─ docs/               技术方案、学院模板、ER 图、接口与实验数据
└─ .github/workflows/  CI / 部署流水线
```

## 文档

- [技术方案](docs/技术方案.md)
- [学院模板与关键要求](docs/templates/README.md)
- [开题报告模板](docs/templates/01_开题报告模板.doc)
- [任务书模板](docs/templates/02_任务书模板.doc)
- [正文模板](docs/templates/04_正文模板.docx)

## 当前状态

- 2026-12-04：仓库初始化，学院模板与需求归档；开题报告撰写中。
- 下一步：确定精简后的数据表清单，初始化后端与前端骨架。

## 说明

本仓库为私有仓库，不提交 `.env`、密钥、服务器密码、数据库备份等敏感内容。
