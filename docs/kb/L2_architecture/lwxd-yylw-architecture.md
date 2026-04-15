---
id: ARCH-LWXD-YYLW-001
title: 论文下单（优优）复刻架构草案
layer: L2_architecture
module: lwxd-yylw
status: draft
owner: engineering
updated_at: 2026-04-03
tags: [architecture, lwxd, yylw, php-migration]
refs:
  - ../L3_modules/lwxd/论文下单模块总览.md
  - ../L4_operations/lwxd-yylw-replication-plan-20260403.md
---

# 背景与目标

- 目标路径：`/lwxd/yylw`（前端主页面）。
- 参考旧系统：`D:\QQ体验版\接受文件\29对接优优0323\29对接优优0323\youyou`。
- 要求：优先单页交互（主页面 + 弹窗/抽屉/Tab），减少多页面跳转。

# 目标架构

## 分层

- 前端：`src/views/lwxd/yylw/index.vue` 单入口。
- 后端 API：`/api/lwxd/yylw/**`。
- 业务服务：`backend/java/.../lwxd/yylw/service/*`。
- 上游网关：`backend/java/.../lwxd/yylw/support/*`（封装优优 API）。
- 持久层：`backend/java/.../lwxd/yylw/mapper/*` + `youyou_*` 表。

## 关键链路

1. 提交任务（论文/改写/润色）：
   - 鉴权 -> 参数校验 -> 预算/扣费预检 -> 调优优 API -> 本地落库 -> 返回 taskId。
2. 轮询状态：
   - 根据 taskId 查询上游状态 -> 本地订单状态同步。
3. 下载结果：
   - 校验订单归属 -> 生成下载链接或代理下载。
4. 失败退款：
   - 仅在“未退款”状态执行一次 -> 写退款流水 -> 回写订单状态。

# 核心设计约束

- 幂等：提交、状态同步、退款都必须支持幂等。
- 事务性：扣费 + 落单 + 日志同事务，或补偿机制。
- 权限：
  - 用户仅能查看自己的论文订单。
  - 管理员可查看全局数据与配置。
- 安全：
  - 禁止拼接 SQL，统一参数化。
  - 控制敏感日志输出，不透出上游 token/cookie。

# 单页 UI 架构（目标）

- 顶部：服务切换（论文生成 / 改写 / 润色）。
- 中部左侧：提交表单区域（动态表单）。
- 中部右侧：价格预估、余额、规则提示。
- 底部：任务列表（可筛选）+ 行内操作（状态、下载、详情）。
- 弹窗/抽屉：
  - 大纲生成弹窗
  - 文件上传弹窗
  - 任务详情抽屉
  - 模板选择弹窗（后续阶段）
