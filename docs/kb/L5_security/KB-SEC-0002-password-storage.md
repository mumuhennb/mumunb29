---
id: KB-SEC-0002
title: 密码明文/MD5 存储与校验风险
layer: L5_security
module: auth
status: review
owner: auth-team
updated_at: 2026-04-02
tags: [security, auth, password, p0]
refs:
  - backend/java/src/main/java/com/qingka/minimal/service/AuthSvc.java
  - backend/java/src/main/java/com/qingka/minimal/dao/UserDao.java
---

# 背景

登录逻辑兼容明文与 MD5，注册/重置流程会写入非强哈希密码。

# 影响

- 数据库泄露后可被快速撞库与复用。
- 不满足主流合规要求。

# 修复方案

1. 新密码统一 `bcrypt`（成本因子按环境设定）。
2. 登录时兼容旧密码：成功后自动迁移为 bcrypt。
3. 去除 MD5 分支，完成迁移后仅保留 bcrypt 校验。
4. 增加密码复杂度与重试限制。

# 验收标准

- 新增用户密码均为 bcrypt hash。
- 旧用户可登录且自动迁移。
- 代码中不再有 MD5 密码校验路径。
