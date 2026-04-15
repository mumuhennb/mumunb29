---
id: MOD-ZXCZ-001
title: 在线充值（ZXCZ）模块总览
layer: L3_modules
module: zxcz
status: review
owner: engineering
updated_at: 2026-04-02
tags: [zxcz, recharge, activity, audit]
refs:
  - ../../L4_operations/zxcz-iterations-p0-p2-20260402.md
---

# 在线充值（ZXCZ）模块总览

## 核心链路
- 概览：`GET /api/grzx/zxcz/overview`
- 订单查询：`GET /api/grzx/zxcz/orders`
- 创建订单：`POST /api/grzx/zxcz/create`
- 拉起支付二维码：`POST /api/grzx/zxcz/qrcode`
- 查询支付状态：`GET /api/grzx/zxcz/status`
- 手动补单：`POST /api/grzx/zxcz/repair`
- 订单导出：`GET /api/grzx/zxcz/orders/export`

## 本次升级点（2026-04-02）
- P0：管理员识别统一到角色语义（`R_SUPER/R_ADMIN/SUPER/ADMIN`）；订单过期状态支持落库（`status=3`）；活动参与由订单标记 `activity_hit` 统计。
- P1：充值记录支持时间范围过滤、CSV 导出；补单支持原因输入并写入审计字段（`repair_uid/repair_reason/repair_time`）。
- P2：活动赠送策略支持配置化：
  - `epay_zs_hd_mode`：`random` / `fixed`
  - `epay_zs_hd_fixed_percent`：固定比例
  - `epay_zs_hd_bonus_cap`：赠送封顶（0 表示不封顶）

## 关键数据字段
- `qingka_wangke_pay.activity_hit`：活动赠送命中标记
- `qingka_wangke_pay.repair_uid`：补单操作人 UID
- `qingka_wangke_pay.repair_reason`：补单原因
- `qingka_wangke_pay.repair_time`：补单时间

## 兼容策略
- 新列采用“运行时探测 + 降级”方案：即使未执行升级 SQL，查询链路仍可回退，不阻断主要支付流程。
- 建议在生产执行迁移脚本：`backend/java/db/seed/20260402_zxcz_order_audit_activity_upgrade.sql`。
