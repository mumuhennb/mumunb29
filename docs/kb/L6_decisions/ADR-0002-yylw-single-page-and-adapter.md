---
id: ADR-0002
title: 优优论文复刻采用单页前端与供应商适配层
layer: L6_decisions
module: lwxd-yylw
status: draft
owner: engineering
updated_at: 2026-04-03
tags: [adr, lwxd, yylw, frontend, backend]
refs:
  - ../L2_architecture/lwxd-yylw-architecture.md
  - ../L4_operations/lwxd-yylw-replication-plan-20260403.md
---

# 背景

- 历史 PHP 代码以 `ajax.php` 单文件承载大量分支逻辑，直接迁移会带来高耦合和高风险。
- 新项目已具备清晰的 Java 模块化能力与前端组件化能力。
- 业务方要求尽量单页化，操作使用弹窗或切换，不拆散到多个页面。

# 决策

1. 前端采用“单主页面 + 弹窗/抽屉 + Tab”模式  
- 入口固定 `/lwxd/yylw`，核心操作不再拆分多路由。

2. 后端采用“供应商适配层”模式  
- 业务层不直接依赖优优接口细节，通过 `support/gateway` 隔离。
- 后续接入土拨鼠/智文复用同一业务层。

3. 迁移策略采用“分阶段重建”，不做 PHP 逐行翻译  
- 先 MVP（论文/改写/润色闭环），后扩展任务书、模板、PPT等。

# 备选方案

1. 直接复刻 PHP 路由与动作（`act`）  
- 优点：短期快  
- 缺点：长期维护成本高，安全/幂等风险大。

2. 前端按功能拆多个页面  
- 优点：开发并行简单  
- 缺点：交互割裂，不符合当前产品诉求。

# 影响

- 正向影响：
  - 迭代节奏更可控，风险可局部隔离。
  - 未来多供应商接入成本更低。
- 负向影响：
  - 首期需要额外设计适配层，初期开发量略增。

# 后续行动

- 先完成 `L4` 计划中的 P0/P1。
- P1 完成后评审是否进入任务书/开题报告扩展。

