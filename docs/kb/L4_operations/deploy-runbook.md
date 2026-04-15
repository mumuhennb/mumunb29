---
id: OPS-DEPLOY-001
title: 部署运行手册（最小版）
layer: L4_operations
module: deploy
status: approved
owner: ops
updated_at: 2026-04-02
tags: [ops, deploy]
refs: []
---

# 部署运行手册（最小版）

## 发布前

1. 执行构建：`pnpm build`、`mvn -DskipTests package`
2. 执行依赖审计：`pnpm audit --prod`
3. 核对 `L5_security/vuln-register.md` 中 P0 项全部关闭

## 发布后

1. 健康检查：`/api/health`
2. 登录链路冒烟：登录/退出/401
3. 安装链路核验：已安装环境访问 `/install` 应被重定向

## 回滚触发条件

- 登录成功率显著下降
- 大量 500/401 异常
- 安装页面不可达或被错误放开
