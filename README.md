# 一念之善

公益志愿服务平台，包含微信小程序端与 PC 管理端。

## 功能模块

- **微信小程序端**：面向志愿者与公益组织，支持活动浏览、报名参与、服务时长与捐赠记录查询等功能
- **PC 管理端**：面向运营人员，覆盖志愿活动管理、捐赠审核、用餐老人与用餐记录、用户档案、资讯发布、统计分析、表彰公示等模块
- **权限体系**：基于 RBAC 的账号 / 角色 / 权限管理，配合 JWT 鉴权与 AOP 操作日志

## 技术栈

| 端 | 技术 |
| --- | --- |
| 微信小程序 | 原生 WXML / WXSS / JavaScript，微信云开发 |
| 前端 | Vue 3 + Vite + TypeScript + Element Plus + ECharts + Pinia + Vue Router + Axios |
| 后端 | JDK 17 + Spring Boot 3.5 + MyBatis-Plus + JWT + BCrypt + Apache POI |
| 数据库 | MySQL 8 |

## 目录结构

```
一念之善/
├── mini/                              微信小程序端
└── pcside/yinian-zhishan-admin/
    ├── admin-api/                     Spring Boot 后端（Maven）
    ├── admin-web/                     Vue 3 前端
    └── docs/                          方案与接口文档
```

## 本地启动

1. 后端：用 JDK 17 打开 `admin-api`，配置 MySQL 连接后运行 Spring Boot 主类
2. 前端：`cd admin-web && npm install && npm run dev`
3. 小程序：用微信开发者工具导入 `mini` 目录

> 隐私文件（实习证明、本地配置、构建产物）已通过 `.gitignore` 排除，不会提交到仓库。
