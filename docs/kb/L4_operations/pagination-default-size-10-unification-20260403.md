---
id: OPS-PAGINATION-DEFAULT-10-20260403
title: 默认每页 10 条统一修复（2026-04-03）
layer: L4_operations
module: frontend
status: done
owner: engineering
updated_at: 2026-04-03
tags: [frontend, table, pagination, consistency]
refs:
  - ../../src/views/ddlb/index.vue
  - ../../src/views/grzx/zxcz/index.vue
  - ../../src/views/xtgl/sppz/wkkg/index.vue
  - ../../src/components/xtgl/sppz/sppz-main.vue
---

# 背景

部分页面分页默认条数仍为 `15/20/25/50/100`，导致列表首屏高度、分页观感不统一。

# 本次落地

1. 将页面可见分页默认值统一为 `10`（`pagination/page/pager/apiParams`）。
2. 将手写分页变量默认值统一为 `10`（如 `recordPageSize`、`logPageSize`、`goodsSize/sourceSize/matchedSize`）。
3. 对不含 `10` 的分页选项补齐 `10`（如 `ddlb`、`grzx/zxcz`、`xtgl/sppz/wkkg`）。
4. 同步修正与默认分页强相关的兜底值（例如 `|| 20` -> `|| 10`）。

# 变更范围

主要覆盖以下模块：

1. `ddlb`
2. `grzx`（`czrz/wdjg/dlgl/zxcz`）
3. `zxsc`（`scjl`）
4. `sxdk`（`taishan/appui/baitan`）
5. `system`（`user/role`）
6. `xtgl`（`jcpz/tzpz/yhpz/zjgl/sppz` 多页面）
7. `djbz/xlph`

# 排除项

`src/views/zxsc/shop/App.vue` 中 `doQueryOrders` 的 `size: 30` 属于“单次查询返回条数上限”，不是用户可切换分页默认值；若改为 10 会减少可见历史订单数量，故本次不调整。

# 验证

1. 代码检索结果显示页面分页默认值已统一为 `10`。
2. 分页选项已确保包含 `10`。

