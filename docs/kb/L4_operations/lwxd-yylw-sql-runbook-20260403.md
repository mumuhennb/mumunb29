---
id: OPS-LWXD-YYLW-SQL-RUNBOOK-20260403
title: LWXD/YYLW 本地执行 SQL 手册（2026-04-03）
layer: L4_operations
module: lwxd-yylw
status: active
owner: engineering
updated_at: 2026-04-03
tags: [ops, sql, navicat, lwxd, yylw]
refs:
  - ../L2_architecture/lwxd-yylw-mvp-skeleton-20260403.md
  - ../L3_modules/lwxd/yylw-mvp-skeleton.md
---

# 执行顺序（Navicat）
1. 执行 `sql/lwxd-menu-fix-top-level.sql`
2. 执行 `sql/lwxd-yylw-mvp.sql`

# 预期结果
- 菜单层级：
  - 一级菜单：`论文下单`
  - 子菜单：`优优论文` / `土拨鼠论文` / `智文论文`
- 新增业务表：
  - `youyou_price_config`
  - `youyou_paper_order`
  - `youyou_deduct_log`
  - `youyou_refund_log`

# 自检 SQL
```sql
SELECT id,pid,name,auth_code,path
FROM qingka_wangke_menus
WHERE auth_code IN ('Lwxd','Yylw','Tbslw','Zwlw')
ORDER BY id;
```

```sql
SELECT service_type,service_name,base_price,status
FROM youyou_price_config
ORDER BY id;
```

# 常见问题
- 菜单仍非中文：
  - 检查是否执行的是 `lwxd-menu-fix-top-level.sql`（不是旧版 seed 脚本）。
- 看不到菜单：
  - 检查 `qingka_wangke_role_menu_auth` 是否存在 `visible` 授权。
- 接口提示 `missing table`：
  - 说明 `lwxd-yylw-mvp.sql` 未执行或执行库不一致。
