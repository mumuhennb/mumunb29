---
id: OPS-LWXD-YYLW-FRONTEND-20260404
title: LWXD/YYLW 单页前端联调版落地记录（2026-04-04）
layer: L4_operations
module: lwxd-yylw
status: active
owner: engineering
updated_at: 2026-04-04
tags: [ops, frontend, lwxd, yylw]
refs:
  - ../L3_modules/lwxd/yylw-mvp-skeleton.md
  - ./lwxd-yylw-sql-runbook-20260403.md
---

# 本次目标
- 将 `#/lwxd/yylw` 从占位页升级为可联调单页。
- 保持“主页面 + 弹窗/抽屉”交互，不拆多路由。

# 已完成
- API 封装新增：
  - `src/api/lwxd/yylwapi.ts`
  - 覆盖 `health/list/detail/titles/outline/submit/status/download`
- 页面升级：
  - `src/views/lwxd/yylw/index.vue`
  - 论文生成/改写/润色三 Tab
  - 题目生成弹窗、提纲生成弹窗
  - 任务列表（查询/分页/状态同步/下载/详情抽屉）
  - 上游未配置时支持 mock 联调提示

# 本地验证
- 已执行：
  - `pnpm -s eslint src/views/lwxd/yylw/index.vue src/api/lwxd/yylwapi.ts --fix`
  - `pnpm -s eslint src/views/lwxd/yylw/index.vue src/api/lwxd/yylwapi.ts`
- 结果：通过

# 联调前置
- 先执行 SQL：
  1. `sql/lwxd-menu-fix-top-level.sql`
  2. `sql/lwxd-yylw-mvp.sql`

# 下一步建议
1. 接入真实文档上传（rewrite/polish document 模式）
2. 增加失败退款幂等校验（订单状态机 + 唯一退款流水）
3. 补 `tbslw/zwlw` 页面与适配网关
