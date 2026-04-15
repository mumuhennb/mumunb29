---
id: OPS-ZXCZ-P0P2-20260402
title: ZXCZ P0/P1/P2 落地记录（2026-04-02）
layer: L4_operations
module: zxcz
status: review
owner: engineering
updated_at: 2026-04-02
tags: [zxcz, p0, p1, p2, recharge]
refs:
  - ../L3_modules/zxcz/README.md
  - ../indexes/backlog.md
---

# ZXCZ P0/P1/P2 落地记录（2026-04-02）

## P0
- 管理员识别一致性：
  - 前端 `isAdmin` 改为优先使用后端 `overview.user.isAdmin`，并以角色回退，不再依赖 `uid===1`。
  - 后端管理员角色统一识别为 `R_SUPER/R_ADMIN/SUPER/ADMIN`，与前端回退语义保持一致。
- 过期订单状态落库：
  - 支付网关返回过期后，订单会由 `status=0` 更新为 `status=3` 并写入 `endtime`。
- 活动参与订单标记：
  - 充值入账时写入 `qingka_wangke_pay.activity_hit`（命中活动赠送=1）。
  - 活动“今日是否参与”优先按订单标记统计，老库无列时回退日志统计。

## P1
- 充值记录筛选增强：
  - 订单列表新增 `startAt/endAt` 时间范围筛选。
- CSV 导出：
  - 新增 `GET /api/grzx/zxcz/orders/export`，返回 CSV 文本与文件名元信息。
- 补单审计字段：
  - 补单接口新增 `reason` 参数。
  - 订单记录增加 `repair_uid/repair_reason/repair_time` 展示与导出。

## P2
- 活动策略配置化：
  - 新增配置键：
    - `epay_zs_hd_mode`（`random` / `fixed`）
    - `epay_zs_hd_fixed_percent`
    - `epay_zs_hd_bonus_cap`
  - 活动赠送支持：
    - 固定比例
    - 区间随机
    - 封顶规则

## 迁移脚本
- `backend/java/db/seed/20260402_zxcz_order_audit_activity_upgrade.sql`
  - `activity_hit`
  - `repair_uid`
  - `repair_reason`
  - `repair_time`

## 本轮校验（2026-04-02）
- 构建校验：
  - `backend/java`: `mvn -q -DskipTests compile` 通过。
  - `frontend`: `pnpm -s build` 通过。
- 配置键一致性校验（WZSZ）：
  - 前端 `buildPayload` 键数 74，后端 `DEFAULTS` 键数 76。
  - 前端提交键在后端白名单中无缺失（`missing=0`）。
  - 后端额外保留键：`online_txzdje`、`online_txzgje`（当前前端未暴露输入项）。
- 运行前置：
  - 若需启用 `activity_hit/repair_*` 审计列，请先执行迁移脚本 `backend/java/db/seed/20260402_zxcz_order_audit_activity_upgrade.sql`。
- 接口联调建议：
  - `GET /api/grzx/zxcz/orders?startAt=YYYY-MM-DD&endAt=YYYY-MM-DD`
  - `GET /api/grzx/zxcz/orders/export`
  - `POST /api/grzx/zxcz/repair`（包含 `reason`）
  - `GET /api/grzx/zxcz/status`（验证过期单 `status=3` 落库）

## 主要改动文件
- 后端
  - `backend/java/src/main/java/com/qingka/minimal/grzx/zxcz/service/impl/ZxczSvcImpl.java`
  - `backend/java/src/main/java/com/qingka/minimal/grzx/zxcz/controller/ZxczCtl.java`
  - `backend/java/src/main/java/com/qingka/minimal/grzx/zxcz/service/ZxczSvc.java`
  - `backend/java/src/main/java/com/qingka/minimal/grzx/zxcz/dto/ZxczRepairReq.java`
  - `backend/java/src/main/java/com/qingka/minimal/xtgl/jcpz/wzsz/service/impl/WzszSvcImpl.java`
- 前端
  - `src/views/grzx/zxcz/index.vue`
  - `src/api/grzx/zxczapi.ts`
  - `src/views/xtgl/jcpz/wzsz/wzsz.vue`
