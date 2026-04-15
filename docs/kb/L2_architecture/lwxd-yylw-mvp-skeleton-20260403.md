---
id: ARCH-LWXD-YYLW-MVP-20260403
title: 论文下单-优优论文 MVP 骨架架构（2026-04-03）
layer: L2_architecture
module: lwxd-yylw
status: in_progress
owner: engineering
updated_at: 2026-04-03
tags: [architecture, lwxd, yylw, mvp]
refs:
  - ../L3_modules/lwxd/yylw-mvp-skeleton.md
  - ../L4_operations/lwxd-yylw-sql-runbook-20260403.md
---

# 目标
- 在现有 `art-design-pro` 中完成优优论文 P0/P1 最小后端骨架。
- 支持单页前端 `/lwxd/yylw` 所需核心接口，不拆分多路由。
- 保持可扩展：后续可接入土拨鼠/智文时复用服务层模式。

# 本次落地
- 新增后端模块：`com.qingka.minimal.lwxd.yylw`
- 分层结构：
  - `YylwCtl`：统一 API 入口（`/api/lwxd/yylw/**`）
  - `YylwSvc / YylwSvcImpl`：业务编排、计费、订单落库
  - `YylwMap`：JdbcTemplate 持久层
  - `YylwGateway`：上游 `ajax.php?act=...` 适配网关
  - `YylwBizEx`：模块业务异常

# 核心链路
1. `submit` 链路：
   - 鉴权 -> 参数校验 -> 价格读取 -> 余额检查 -> 上游调用/本地 mock -> 落单 -> 扣费流水
2. `status` 链路：
   - 本地订单查询 -> 上游状态同步（可选）-> 本地状态更新
3. `download` 链路：
   - 已完成任务优先走本地 `result_url`，否则按上游规则拼接下载地址

# 接口清单（MVP）
- `GET /api/lwxd/yylw/health`
- `GET /api/lwxd/yylw/list`
- `GET /api/lwxd/yylw/detail/{id}`
- `POST /api/lwxd/yylw/titles`
- `POST /api/lwxd/yylw/outline`
- `POST /api/lwxd/yylw/paper/submit`
- `POST /api/lwxd/yylw/rewrite/submit`
- `POST /api/lwxd/yylw/polish/submit`
- `POST /api/lwxd/yylw/status`
- `POST /api/lwxd/yylw/download`

# 数据层约束
- 本次 MVP 使用四张表：
  - `youyou_price_config`（历史方案，已由 `qingka_wangke_huoyuan.goods_pz.yylw_service_config` 取代）
  - `youyou_paper_order`
  - `youyou_deduct_log`
  - `youyou_refund_log`
- SQL 文件位于根目录：`sql/lwxd-yylw-mvp.sql`

# 演进约束
- 当前实现优先“可联调 + 可扩展”，不是完整业务终态。
- 上传文档真实文件流与自动退款幂等将在下一阶段加强。
