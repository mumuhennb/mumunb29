---
id: KB-SEC-0003
title: 前端 XSS 风险面（v-html/危险 HTML）
layer: L5_security
module: frontend
status: review
owner: frontend-team
updated_at: 2026-04-02
tags: [security, xss, frontend, p0]
refs:
  - src/views/index/index.vue
  - src/views/grzx/tongzhi/TongzhiReadDialog.vue
  - src/views/djbz/bzzx/index.vue
  - src/views/sxdk/taishan/index.vue
---

# 背景

项目中存在多处将不可信内容直接注入 HTML 的实现。

# 影响

- 攻击者可通过内容注入执行脚本。
- 可能导致账号劫持、数据泄露、后台操作伪造。

# 修复方案

1. 优先将高风险点改为纯文本渲染。
2. 必须保留富文本场景时，使用严格白名单净化。
3. 禁用 `dangerouslyUseHTMLString` 动态拼接外部内容。
4. 补充 XSS 测试用例与扫描规则。

# 验收标准

- 关键入口注入 `<script>`、事件属性、`javascript:` 均不执行。
- 页面展示与交互不回归。
