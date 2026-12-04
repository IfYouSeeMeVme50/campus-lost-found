# 校园失物招领系统（本科毕业设计）

基于图像特征与时空信息融合的校园失物招领平台。Web 端 + 微信小程序/H5 双端运行，覆盖失物发布、拾得登记、分类检索、智能匹配、双向推荐、私密线索验证、认领审核、交付预约、争议与举报处理等流程。

## 技术栈

| 层 | 选型 |
|---|---|
| 后端 | Java 17 + Spring Boot 3 + MyBatis-Plus + Spring Security + JWT |
| 数据库 | TiDB Cloud Serverless（云，MySQL 兼容）；MySQL 8（本地） |
| 图片存储 | Cloudinary（云）；本地 uploads（验收） |
| Web | Vue 3 + Vite + TypeScript + Element Plus + ECharts |
| 移动端 | uni-app（Vue3 + TypeScript）→ 微信小程序 + H5 |
| 部署 | Render 免费实例（预览）+ Docker Compose（验收）；GitHub Actions |
| 文档 | springdoc-openapi + Mermaid ER 图 |

## 目录结构（规划）

```
campus-lost-found/
├─ backend/            Spring Boot 3 + MyBatis-Plus + Flyway
├─ web/                Vue3 + Element Plus（学生 Web + 管理端）
├─ miniapp/            uni-app（微信小程序 + H5）
├─ deploy/             docker-compose.yml、Nginx 配置、备份脚本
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

- 2026-12-04：技术选型定稿（Spring Boot + TiDB Cloud + Cloudinary + uni-app）；仓库初始化，学院模板归档。
- 下一步：开题报告框架、ER 图、后端与前端骨架。

## 说明

本仓库为私有仓库，不提交 `.env`、密钥、数据库密码、Cloudinary 密钥、服务器密码等敏感内容。
