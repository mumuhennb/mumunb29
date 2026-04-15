---
id: MOD-INSTALL-001
title: Install 模块知识总览
layer: L3_modules
module: install
status: approved
owner: team
updated_at: 2026-04-02
tags: [module, install]
refs: []
---

# Install 模块知识总览

## 关键入口

- 后端：`backend/java/src/main/java/com/qingka/minimal/install/controller/InstallCtl.java`
- 前端：`src/views/install/index.vue`
- 路由守卫：`src/router/guards/beforeEach.ts`

## 风险与关注

- 安装接口白名单与守卫逻辑一致性
- 已安装后关闭执行类接口
- 安装参数审计与最小暴露
