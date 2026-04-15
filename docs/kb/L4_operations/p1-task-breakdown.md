---
id: OPS-P1-BREAKDOWN-001
title: P1 安全加固任务拆分与落地记录
layer: L4_operations
module: remediation
status: review
owner: engineering
updated_at: 2026-04-02
tags: [ops, p1, security, auth, dependency]
refs:
  - ../indexes/backlog.md
  - ../L4_operations/remediation-iterations-plan.md
  - ../L5_security/KB-SEC-0005-token-lifecycle.md
  - ../L5_security/KB-SEC-0006-dependency-waiver-xlsx.md
---

# P1 安全加固任务拆分与落地记录

## 总览

| 任务 | 状态 | 目标 | 落地结果 |
|---|---|---|---|
| P1-01 Token 体系改造 | review | access 短期有效、refresh 轮换、支持服务端失效 | 已完成后端会话票据与刷新接口，前端实现 401 自动刷新单飞 |
| P1-02 依赖漏洞治理 | review | 优先治理 xlsx/lodash/vite 链路 | 可修复高危已处理，生产依赖仅剩 xlsx 两项 high（已豁免登记） |
| P1-03 安全头与上传校验 | review | CSP + nosniff + Referrer-Policy；上传类型大小校验 | 已增加全局安全头过滤器与图片扩展名/MIME/签名一致性校验 |

## P1-01 文件与模块
- 后端 Token 生命周期与会话失效
  - `backend/java/src/main/java/com/qingka/minimal/security/TokenBox.java`
  - `backend/java/src/main/java/com/qingka/minimal/service/AuthSvc.java`
  - `backend/java/src/main/java/com/qingka/minimal/controller/AuthCtl.java`
  - `backend/java/src/main/java/com/qingka/minimal/dto/RefreshTokenReq.java`
  - `backend/java/src/main/java/com/qingka/minimal/config/WebCfg.java`
- 前端自动续期链路
  - `src/utils/http/index.ts`
  - `src/api/auth.ts`
  - `src/types/api/api.d.ts`

## P1-02 文件与模块
- 依赖升级与生产依赖面收敛
  - `package.json`
  - `pnpm-lock.yaml`
- 关键动作
  - `axios` 升级至 `^1.14.0`
  - `element-plus` 升级至 `^2.13.6`
  - `vite` 升级至 `^7.3.1`
  - `@vitejs/plugin-vue` 升级至 `^6.0.5`
  - `@tailwindcss/vite` 与 `tailwindcss` 从 `dependencies` 迁至 `devDependencies`
  - 通过 `pnpm.overrides` 固定 `preact=10.27.3`（修复传递链路风险）

## P1-03 文件与模块
- 全局安全响应头
  - `backend/java/src/main/java/com/qingka/minimal/config/SecurityHeadersFilter.java`
- 上传校验（扩展名 + MIME + 文件头签名 + 大小）
  - `backend/java/src/main/java/com/qingka/minimal/djbz/ddfk/service/impl/DdfkSvcImpl.java`

## 验证记录（2026-04-02）
- 后端编译
  - `mvn -q -DskipTests compile`：通过
- 前端构建
  - `pnpm -s build`：通过
- 生产依赖审计
  - `pnpm audit --prod`：仅剩 `xlsx` 2 项 high，当前无可用官方修复版本

## 残余风险
- `xlsx` 漏洞仍在审计库中标记为 high，已在 `KB-SEC-0006` 建立临时风险豁免；需持续跟踪上游修复并在可升级时立即消除豁免。
