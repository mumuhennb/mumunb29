---
id: OPS-LWXD-YYLW-PLAN-20260403
title: 优优论文复刻计划（单页化实施）
layer: L4_operations
module: lwxd-yylw
status: in_progress
owner: engineering
updated_at: 2026-04-03
tags: [ops, plan, lwxd, yylw, migration]
refs:
  - ../L2_architecture/lwxd-yylw-architecture.md
  - ../L3_modules/lwxd/论文下单模块总览.md
  - ../L6_decisions/ADR-0002-yylw-single-page-and-adapter.md
---

# 目标

- 在 `/lwxd/yylw` 完成优优论文对接复刻。
- 前端尽量保持单主页面，减少路由拆分。
- 后端按现有 Java 架构重建，不直接拷贝 PHP 逻辑。

# 旧系统输入

- 目录：`D:\QQ体验版\接受文件\29对接优优0323\29对接优优0323\youyou`
- 关键文件：
  - `ajax.php`（核心业务入口，约 80+ 动作）
  - `yysdk/Api.php`（上游接口映射）
  - `yysdk/http.php`（token/cookie 机制）
  - `update.sql`（youyou_* 表）

# 分阶段执行

## P0：基建与安全兜底（1-2 天）

- 建表（MVP 必需表）与索引。
- 新建模块骨架：`lwxd/yylw` controller/service/mapper/support。
- 实现上游客户端基础能力：
  - 统一 HTTP 封装
  - token 失效自动重登重试
- 实现统一异常与审计日志。

交付物：
- SQL 迁移脚本（MVP）
- `/api/lwxd/yylw/health` 探活接口

## P1：MVP 业务闭环（2-4 天）

- 论文生成：
  - 标题建议
  - 提纲生成
  - 提交任务
  - 状态查询
  - 下载
- 改写/润色（文本+文档）提交/状态/下载
- 订单列表（当前用户/管理员）
- 余额扣费 + 失败退款（幂等）

交付物：
- `/lwxd/yylw` 单页可完整跑通核心流程

## P2：体验和稳定性（1-2 天）

- 前端单页优化：
  - Tab 任务区
  - 弹窗化操作流程
  - 详情抽屉
- 后端稳定性增强：
  - 轮询节流
  - 批量同步
  - 失败重试治理

交付物：
- 联调验收清单 + 回归结果

## P3：扩展能力（后续）

- 任务书/开题报告联动
- 模板管理与格式解析
- 土拨鼠/智文适配抽象层复用

# 风险与对策

1. 余额重复退款风险  
- 对策：增加退款唯一约束与幂等检查（订单状态机）。

2. 上游接口不稳定  
- 对策：重试+熔断+超时分级，写失败明细日志。

3. PHP 历史逻辑过大  
- 对策：先做 MVP，按业务价值逐段迁移，拒绝一次性“大爆炸”。

4. 敏感信息泄漏  
- 对策：日志脱敏，不落 token/cookie/raw payload。

# 验收标准（MVP）

- 单页可完成：提交 -> 状态 -> 下载。
- 扣费正确，失败可回滚退款且不重复。
- 用户数据隔离正确（普通用户不可见他人订单）。
- 管理员可见全量订单与关键日志。
