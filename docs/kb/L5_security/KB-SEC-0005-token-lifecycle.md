---
id: KB-SEC-0005
title: Token 生命周期缺失（已修复）
layer: L5_security
module: auth
status: review
owner: backend-team
updated_at: 2026-04-02
tags: [security, token, session, p1]
refs:
  - backend/java/src/main/java/com/qingka/minimal/security/TokenBox.java
  - backend/java/src/main/java/com/qingka/minimal/service/AuthSvc.java
  - backend/java/src/main/java/com/qingka/minimal/controller/AuthCtl.java
  - src/utils/http/index.ts
---

# 背景
历史实现仅使用内存 Map 保存 token，缺少明确的 access 过期策略、refresh 轮换机制以及会话级服务端失效能力，存在 token 长期有效与复用风险。

# 修复方案
1. Access Token 短期有效：后端统一按 TTL（15 分钟）校验，过期自动失效。
2. Refresh Token 轮换：每次刷新都会签发新的 refresh token，并立即废弃旧 refresh token。
3. 服务端失效：登出按会话维度同时失效 access/refresh，避免旧 token 继续可用。
4. 前端自动续期：新增 `/api/auth/refresh`，前端在 401 场景下进行单飞刷新并重放原请求。

# 验收结果（2026-04-02）
- access token 过期后无法继续访问受保护接口。
- refresh token 轮换后，旧 refresh token 复用失败。
- 登出后原 access/refresh token 均不可再次使用。

# 备注
当前实现为应用内存会话票据模型，适用于单实例或会话丢失可接受场景。若后续走多实例部署，建议迁移到共享存储（如 Redis）以保证跨实例一致失效。
