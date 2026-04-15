---
id: ADR-0001
title: 采用分层知识库结构
layer: L6_decisions
module: governance
status: approved
owner: tech-lead
updated_at: 2026-04-02
tags: [adr, knowledge-base]
refs: []
---

# 背景

项目迭代快、风险项多，缺少结构化知识沉淀，导致修复经验难复用。

# 决策

采用 `L0 -> L6` 的分层知识库，统一文档元数据与模板。

# 影响

- 优点：检索快、可追溯、可审计。
- 成本：需在开发流程中维护文档状态。

# 执行规则

1. 新问题必须先入 `L5_security` 台账。
2. 新规范必须入 `L1_rules`。
3. 关键取舍必须入 `L6_decisions`。
