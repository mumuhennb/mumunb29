---
id: RULE-SEC-BASELINE
title: 项目安全基线
layer: L1_rules
module: global
status: approved
owner: team
updated_at: 2026-04-02
tags: [security, baseline]
refs: []
---

# 项目安全基线

## 认证与会话

- 访问控制必须依赖服务端鉴权，不信任前端状态。
- 未授权返回 HTTP 401，禁止使用 HTTP 200 包装未授权。
- Access Token 必须有过期时间；Refresh Token 必须可吊销。

## 凭据与密码

- 禁止明文密码存储。
- 禁止 MD5/SHA1 作为密码哈希。
- 密码统一使用 `bcrypt`（或 `argon2`）。

## 输入与输出

- 对不可信输入做长度、格式、类型校验。
- 前端禁止直接渲染不可信 HTML。
- `v-html`/`dangerouslyUseHTMLString` 仅允许在经过白名单净化后使用。

## 安装与初始化

- 安装接口仅在“未安装状态”可用。
- 安装完成后自动关闭安装写入接口。
- 安装执行需附带一次性令牌或来源限制。

## 依赖治理

- 生产依赖 `high/critical` 漏洞不得带病上线。
- 每次发布前运行依赖审计并记录结果。
