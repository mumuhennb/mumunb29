---
id: OPS-TABLE-PAGINATION-20260403
title: 表格分页位置全局排查与统一修复（2026-04-03）
layer: L4_operations
module: frontend
status: done
owner: engineering
updated_at: 2026-04-03
tags: [frontend, table, pagination, layout]
refs:
  - ../../src/components/core/tables/art-table/style.scss
  - ../../src/assets/styles/core/app.scss
---

# 背景

多个管理页出现分页位置不一致：部分页面分页显示在卡片中段，部分页面分页不居中。

# 排查结论

1. 框架层默认样式未强制“分页贴底”，依赖页面局部样式补齐，导致不同页面行为不一致。  
2. 少量页面显式将分页设置为 `align: 'right'`，导致与其它页面视觉不统一。  
3. 不是数据库字段问题，也不是后端接口问题。

# 落地修复

## 框架层

1. `src/components/core/tables/art-table/style.scss`  
   - `art-table` 增加纵向 flex 容器能力（`display:flex; flex-direction:column; min-height:0`）。  
   - `el-table` 增加 `flex:1; min-height:0`。  
   - 分页容器改为 `margin-top:auto`，并用 `padding-top:13px` 保留间距，实现“自动贴底”。

2. `src/assets/styles/core/app.scss`  
   - `art-table-card .el-card__body` 增加 `display:flex; flex-direction:column; min-height:0`，统一卡片体布局基线。

3. `src/components/core/tables/art-table/index.vue`  
   - 分页显示条件从“仅有数据”改为“存在分页配置即显示”，空数据时也保留分页区，避免视觉挤压。

4. `src/components/core/tables/art-table/style.scss` + `src/assets/styles/core/app.scss`  
   - 为有分页的表格增加默认最小高度（桌面 `420px`，移动端 `320px`），少数据/空数据时保持稳定卡片体感。

## 页面层（分页对齐统一）

以下页面 `paginationOptions.align` 从 `right` 调整为 `center`：

1. `src/views/ddlb/index.vue`
2. `src/views/sxdk/appui/index.vue`
3. `src/views/sxdk/baitan/index.vue`
4. `src/views/sxdk/taishan/index.vue`
5. `src/views/xtgl/yhpz/djsz/index.vue`

手写分页容器同步改为居中：

1. `src/views/xtgl/tzpz/tdzh/index.vue`（`.pager`）
2. `src/views/xtgl/tzpz/fszx/index.vue`（`.pager`）
3. `src/views/xtgl/jcpz/yhgl/index.vue`（`.pager-wrap`）

# 验证记录

1. 全局检索确认 `src/views` 下无 `align: 'right' as const` 的分页配置残留。  
2. 类型检查通过：`pnpm -s vue-tsc --noEmit --pretty false`。

# 影响说明

1. 统一了表格分页在有剩余高度场景下的底部落位。  
2. 分页横向对齐统一为居中（此前右对齐页面已调整）。  
3. 仅涉及前端样式与分页配置，不影响接口与数据库结构。
4. 空数据列表会显示分页栏（total=0），以保证列表区域布局稳定。
