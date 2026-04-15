---
id: MOD-AUTH-README
title: Auth 模块知识总览
layer: L3_modules
module: auth
status: approved
owner: team
updated_at: 2026-04-02
tags: [module, auth]
refs: []
---

# Auth 模块知识总览

## 关键入口

- 后端：`backend/java/src/main/java/com/qingka/minimal/controller/AuthCtl.java`
- 服务：`backend/java/src/main/java/com/qingka/minimal/service/AuthSvc.java`
- 前端：`src/views/auth/login/index.vue`

## 推荐阅读顺序

1. `L5_security/KB-SEC-0001-captcha.md`
2. `L5_security/KB-SEC-0002-password-storage.md`
3. `L5_security/KB-SEC-0005-token-lifecycle.md`

## 回归测试关注点

- 登录成功/失败路径
- 验证码过期与复用
- 登出后 token 失效
- 401 触发前端重定向
