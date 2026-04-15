---
id: MOD-LWXD-YYLW-MVP-20260403
title: LWXD/YYLW 模块骨架说明（2026-04-03）
layer: L3_modules
module: lwxd-yylw
status: in_progress
owner: engineering
updated_at: 2026-04-03
tags: [module, lwxd, yylw, backend]
refs:
  - ../../L2_architecture/lwxd-yylw-mvp-skeleton-20260403.md
  - ../../L4_operations/lwxd-yylw-sql-runbook-20260403.md
---

# 文件结构
- `backend/java/src/main/java/com/qingka/minimal/lwxd/yylw/YylwCtl.java`
- `backend/java/src/main/java/com/qingka/minimal/lwxd/yylw/service/YylwSvc.java`
- `backend/java/src/main/java/com/qingka/minimal/lwxd/yylw/service/impl/YylwSvcImpl.java`
- `backend/java/src/main/java/com/qingka/minimal/lwxd/yylw/mapper/YylwMap.java`
- `backend/java/src/main/java/com/qingka/minimal/lwxd/yylw/support/YylwGateway.java`
- `backend/java/src/main/java/com/qingka/minimal/lwxd/yylw/exception/YylwBizEx.java`

# SQL 资源
- 菜单修正（一级菜单）：
  - `sql/lwxd-menu-fix-top-level.sql`
- 优优论文 MVP 建表：
  - `sql/lwxd-yylw-mvp.sql`

# 行为说明
- 当 `qingka_wangke_huoyuan` 中不存在 `pt=yylw/youyou` 上游配置时：
  - `titles/outline` 返回 mock 数据，便于前端本地联调。
  - 提交接口会创建 `mock_pending` 订单并正常扣费入账。
- 当存在上游配置时：
  - 通过 `YylwGateway` 调用 `ajax.php?act=...` 风格接口。

# 计费规则（当前）
- `paper`：按 `word_count / 1000` 向上取整计费。
- `rewrite_text/polish_text`：按 `word_count / 1000` 向上取整计费。
- `rewrite_document/polish_document`：按每次 1 份计费。
- 最终价格：`base_price * addprice * quantity`。

# 后续待办
- 增加“失败自动退款”的幂等保障（事务 + 唯一约束）。
- 增加文档上传流与结果文件代理下载。
- 增加后台人工重试/补偿接口。

## 2026-04-04 前端联调增量

- 页面：`src/views/lwxd/yylw/index.vue` 已完成单页联调版。
- API：`src/api/lwxd/yylwapi.ts` 已覆盖核心接口。
- 记录：`docs/kb/L4_operations/lwxd-yylw-single-page-frontend-20260404.md`。
