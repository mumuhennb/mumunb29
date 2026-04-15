---
id: KB-SEC-0001
title: 登录验证码明文返回风险
layer: L5_security
module: auth
status: review
owner: auth-team
updated_at: 2026-04-02
tags: [security, auth, captcha, p0]
refs:
  - backend/java/src/main/java/com/qingka/minimal/service/AuthSvc.java
  - src/views/auth/login/index.vue
---

# 背景

当前验证码接口会将验证码答案直接返回给前端，导致验证码失去防护意义。

# 影响

- 自动化脚本可直接读取验证码答案后登录。
- 登录防爆破能力显著下降。

# 修复方案

1. 接口仅返回 `captchaId` 与图片（或图片二进制/URL），不返回答案。
2. 验证码服务端保存哈希值，不保存明文。
3. 验证码一次性消费，校验后立即失效。
4. 增加过期时间与请求频率限制。

# 验收标准

- 抓包中不出现验证码明文。
- 同一个 `captchaId` 第二次提交必失败。
- 过期验证码提交失败。
