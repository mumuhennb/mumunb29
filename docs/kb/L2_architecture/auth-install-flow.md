---
id: ARCH-AUTH-INSTALL-001
title: 鉴权与安装链路
layer: L2_architecture
module: auth-install
status: approved
owner: team
updated_at: 2026-04-02
tags: [architecture, auth, install]
refs: []
---

# 鉴权与安装链路

## 当前链路（摘要）

1. 前端路由守卫请求 `/api/install/status` 判断是否已安装。
2. 若未安装，前端跳转 `/install`。
3. 业务 API 由 `AuthGate` 拦截，读取 `Authorization` token。
4. 登录后 token 存于 `TokenBox`（内存 map）。

## 风险点

- 安装接口是否在鉴权白名单中必须与路由守卫逻辑一致。
- 若安装接口被鉴权拦截，前端可能无法完成安装引导。
- token 仅内存保存且无 TTL，不满足生产会话治理要求。

## 目标链路

1. `/api/install/status` 对未登录可访问。
2. `/api/install/execute` 仅未安装可调用，且需安装令牌。
3. 登录签发短效 Access Token + 可轮换 Refresh Token。
4. 网关与后端统一使用 401/403 语义。
