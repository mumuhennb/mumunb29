# LWXD ADZS 非写作中心 Tab 对齐（PHP 版）- 2026-04-06

## 范围
- 页面：`/#/lwxd/adzs`
- 本次聚焦：除“写作中心”外的 9 个 Tab。
- 对齐目标：`D:\QQ浏览器\下载\爱点助手2.0\爱点助手2.0\adlw\page\...` 旧版 PHP 页面流程、字段与操作。

## 本次完成

### 1) 订单页完整落地
- `src/views/lwxd/adzs/tabs/TabOrderAction.vue`
  - 新增并接入：写作中心订单页。
  - 对齐旧版 `order/actionlist.php`：
    - 筛选：订单类型（开题/任务书/实习报告/实习日志）+ 关键词。
    - 列：订单号、标题、模板、订单类型、文献数量、金额、状态、创建时间。
    - 操作：同步、下载（按状态与上游地址判定）。
- `src/views/lwxd/adzs/tabs/TabOrderCheck.vue`
  - 重写并对齐 `order/checkorders.php`：
    - 解析 `conjson` 的 `type/level`（full/weipu/paperpass/paper + normal/deep）。
    - 列：订单号、标题、降重类型、降重程度、金额、处理状态、创建时间。
    - 操作：同步、下载。
- `src/views/lwxd/adzs/tabs/TabOrderPaper.vue`
  - 修复文案与字段展示，保留旧版论文订单字段语义。
- `src/views/lwxd/adzs/tabs/TabOrderPpt.vue`
  - 修复文案与字段展示，保留旧版 PPT 订单字段语义（含预览）。

### 2) 与现有状态管理对齐
- 复用 `src/views/lwxd/adzs/index.vue` 既有 store 与方法：
  - `load/search/reset/onSizeChange`
  - `syncOrder/downloadOrder/onPptPreview`
- 写作中心订单过滤继续走 `scene/actiontype` 机制，与后端 `fetchAdzsList(scene=...)` 对齐。

## 校验
- 已执行：
  - `pnpm -s eslint --fix src/views/lwxd/adzs/tabs/TabOrderAction.vue src/views/lwxd/adzs/tabs/TabOrderCheck.vue src/views/lwxd/adzs/tabs/TabOrderPaper.vue src/views/lwxd/adzs/tabs/TabOrderPpt.vue --ext .vue`
  - `pnpm -s eslint src/views/lwxd/adzs/tabs/TabOrderAction.vue src/views/lwxd/adzs/tabs/TabOrderCheck.vue src/views/lwxd/adzs/tabs/TabOrderPaper.vue src/views/lwxd/adzs/tabs/TabOrderPpt.vue --ext .vue`

## 配置与价格口径
- 前后端价格/扣费统一口径仍为：
  - `qingka_wangke_huoyuan.goods_pz.adzs_service_config`
- 本次新增 SQL 仅做 goods_pz 关键服务项兜底，不涉及表结构变更。

## 关联 SQL
- `sql/09_爱点论文非写作中心Tab对齐配置补丁.sql`
