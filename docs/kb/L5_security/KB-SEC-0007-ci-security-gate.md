---
id: KB-SEC-0007
title: CI 安全闸门缺失（已修复）
layer: L5_security
module: devops
status: review
owner: devops
updated_at: 2026-04-02
tags: [security, ci, sast, sca, dast, encoding, p2]
refs:
  - ../../.github/workflows/security-quality-gate.yml
  - ../../scripts/quality/check-encoding.mjs
  - ../../scripts/i18n/check-locales.mjs
  - ../../scripts/security/pnpm-audit-gate.mjs
  - ../../scripts/security/dast-smoke.mjs
---

# 背景
历史流程缺少统一的 CI 安全闸门，存在以下风险：
- 新引入高危依赖无法在 PR 阶段被阻断。
- 编码与 i18n 漂移无法自动发现。
- 缺少基础动态探测，安全回归易漏检。

# 修复方案
1. 新增 `security-quality-gate` 工作流，在 PR 阶段执行：
   - 编码检查（UTF-8/BOM/疑似乱码片段）
   - i18n 键一致性检查（zh/en）
   - 前后端构建编译验证
2. 引入 SCA 闸门：
   - 通过 `pnpm audit --prod --json` + 脚本化策略执行 high/critical 阻断
   - 支持可审计豁免清单（`security/waivers/pnpm-audit-waiver.json`）
3. 引入 SAST：
   - CI 集成 Semgrep 安全规则集
4. 引入基础 DAST：
   - 对预览站点执行基础探测脚本，验证无 5xx 与常见 payload 反射

# 验收结果（2026-04-02）
- 已在仓库内落地 CI 工作流与检查脚本。
- 未豁免 high/critical 依赖漏洞将触发 CI 失败。
- 编码和语言包漂移将在 PR 阶段提前暴露。
- 本地复核命令通过：`pnpm run check:encoding`、`pnpm run check:i18n`、`pnpm run check:sca`、`pnpm run check:dast`、`pnpm run ci:security-gate`。
- `pnpm audit --prod` 当前仍显示 `xlsx` 2 项 high，已通过审计豁免文件受控管理（仅因上游暂无官方补丁）。

# 残余风险
- 当前 DAST 为基础 smoke 级别，覆盖面有限；后续建议引入 ZAP baseline 深化规则。
