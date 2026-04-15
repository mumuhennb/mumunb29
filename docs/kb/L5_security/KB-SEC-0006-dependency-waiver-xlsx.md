---
id: KB-SEC-0006
title: xlsx 高危漏洞风险豁免（临时）
layer: L5_security
module: dependency
status: review
owner: security
updated_at: 2026-04-02
tags: [security, dependency, xlsx, waiver, p1]
refs:
  - ../L4_operations/p1-task-breakdown.md
  - ../indexes/backlog.md
---

# 背景
`pnpm audit --prod` 显示 `xlsx` 存在 2 项 high：
- `GHSA-4r6h-8v6p-xvw6`（Prototype Pollution）
- `GHSA-5pgg-2g8v-p4x9`（ReDoS）

截至 2026-04-02，审计结果未给出可直接升级的官方修复版本（patched versions 显示 `<0.0.0`）。

# 影响面
- 相关功能位于 Excel 导入/导出链路。
- 触发前提通常为已登录用户主动上传或处理 Excel 文件。
- 在恶意构造文件场景下仍可能存在可利用风险。

# 临时补偿控制
1. 保持导入/导出能力在鉴权后使用，禁止匿名触达。
2. 上传链路已增加类型、大小与签名校验（P1-03）。
3. 每周复核一次上游修复状态，出现可用官方补丁后优先升级。

# 豁免退出条件
1. 一旦上游发布可用官方修复版本，下一次迭代必须完成升级并移除豁免。
2. 若出现可影响当前业务场景的有效 PoC，豁免立即失效并进入紧急修复流程。
