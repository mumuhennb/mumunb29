---
id: OPS-P2-BREAKDOWN-001
title: P2 质量与乱码治理任务拆分与落地记录
layer: L4_operations
module: remediation
status: review
owner: engineering
updated_at: 2026-04-02
tags: [ops, p2, i18n, encoding, ci, security]
refs:
  - ../indexes/backlog.md
  - ../L5_security/KB-SEC-0007-ci-security-gate.md
---

# P2 质量与乱码治理任务拆分与落地记录

## 总览

| 任务 | 状态 | 目标 | 落地结果 |
|---|---|---|---|
| P2-01 中文乱码专项修复 | review | 统一 UTF-8 源码与资源，清理乱码字符串 | 已修复核心 auth 页面与后端关键报错乱码，并新增编码检查脚本 |
| P2-02 文案与 i18n 整理 | review | 硬编码文案迁移到语言包，避免编码漂移 | 已迁移登录/找回密码核心硬编码文案，新增中英文键一致性校验 |
| P2-03 CI 安全闸门 | review | 引入 SAST/SCA/基础 DAST 与编码检查 | 已新增 GitHub Actions 工作流与本地检查脚本（含 SCA 豁免治理） |

## P2-01 文件与模块
- 核心页面修复
  - `src/views/auth/login/index.vue`
  - `src/views/auth/forget-password/index.vue`
- 后端关键错误提示修复
  - `backend/java/src/main/java/com/qingka/minimal/service/AuthSvc.java`
  - `backend/java/src/main/java/com/qingka/minimal/djbz/ddfk/service/impl/DdfkSvcImpl.java`
- 编码巡检脚本
  - `scripts/quality/check-encoding.mjs`

## P2-02 文件与模块
- 语言包补齐与文案迁移
  - `src/locales/langs/zh.json`
  - `src/locales/langs/en.json`
  - `src/views/auth/login/index.vue`
  - `src/views/auth/forget-password/index.vue`
- 语言包一致性校验
  - `scripts/i18n/check-locales.mjs`

## P2-03 文件与模块
- CI 闸门工作流
  - `.github/workflows/security-quality-gate.yml`
- SCA 闸门脚本与豁免配置
  - `scripts/security/pnpm-audit-gate.mjs`
  - `security/waivers/pnpm-audit-waiver.json`
- 基础 DAST 脚本
  - `scripts/security/dast-smoke.mjs`
- npm 脚本入口
  - `package.json`

## 验证记录（2026-04-02）
- 编码检查：`pnpm run check:encoding`（通过）
- i18n 键一致性：`pnpm run check:i18n`（通过）
- 后端编译：`mvn -q -DskipTests compile`（通过）
- 前端构建：`pnpm -s build`（通过）
- SCA 闸门：`pnpm run check:sca`（通过，high/critical=2，均为已登记豁免 `xlsx`）
- 基础 DAST 烟测：`pnpm run check:dast`（通过）
- 聚合闸门：`pnpm run ci:security-gate`（通过）

## 验收说明
- 核心页面（登录/注册/找回）中英文切换正常，关键文案来自语言包。
- 后端关键认证提示为正常中文，未出现乱码回归。
- 新 PR 触发 CI 时，未豁免 high/critical 依赖漏洞将直接阻断。
- 当前仅保留 `xlsx` 上游无补丁风险豁免，后续需持续跟踪并及时解除。
