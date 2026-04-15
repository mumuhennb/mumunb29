---
id: KB-SEC-0004
title: 安装流程鉴权与可达性冲突
layer: L5_security
module: install
status: review
owner: fullstack-team
updated_at: 2026-04-02
tags: [security, install, guard, p0]
refs:
  - backend/java/src/main/java/com/qingka/minimal/config/WebCfg.java
  - backend/java/src/main/java/com/qingka/minimal/install/controller/InstallCtl.java
  - src/router/guards/beforeEach.ts
---

# 背景

安装接口与路由守卫逻辑存在耦合，一旦接口被鉴权拦截，未安装环境可能无法进入安装闭环。

# 影响

- 首次部署可能卡在登录/安装跳转。
- 误配置下可能暴露安装执行接口。

# 修复方案

1. 明确 `/api/install/status` 为公开只读接口。
2. `execute/calibrate` 仅未安装状态可调用，且需一次性安装令牌。
3. 已安装后强制关闭安装写接口。
4. 守卫失败时不得静默放行，应明确降级策略和告警。

# 验收标准

- 未安装可正常进入并完成安装。
- 已安装环境无法重复执行安装写入。
