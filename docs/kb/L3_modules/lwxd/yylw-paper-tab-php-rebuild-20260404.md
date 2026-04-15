---
id: MOD-LWXD-YYLW-PAPER-TAB-REBUILD-20260404
title: LWXD/YYLW 论文写作 Tab PHP 复刻落地（2026-04-04）
layer: L3_modules
module: lwxd-yylw
status: active
owner: engineering
updated_at: 2026-04-04
tags: [lwxd, yylw, paper-tab, php-parity, hypz]
---

# 目标
在 `/lwxd/yylw` 中对 `论文写作` Tab 做 1:1 PHP 流程复刻，修复“生成大纲网络异常/下载异常/功能不可用”等问题，并保持与 `hypz` 上游配置页一致。

# 本次改动
1. 页面层重构
- 重建 `src/views/lwxd/yylw/tabs/TabPaper.vue`。
- 修复并重建父页 `src/views/lwxd/yylw/index.vue`（清除编码损坏导致的标签与字符串断裂）。
- 顶部“订单表/价格表/扣费流水/上游配置”状态卡不再显示。

2. 论文写作流程（PHP 对齐）
- 论文标题 + 生成题目弹窗（换一批/选择）。
- 字数档位选择（3000~20000）。
- 生成大纲时支持 2/3 级目录选择。
- 可编辑大纲树：章节/小节/三级标题新增删除。
- 支持开题报告 `.docx` 上传解析并回填标题/字数/专业/大纲。
- 开关项：图表、表格、附录、引用标注。
- 附加项：任务书、开题、降 AIGC。
- 模板选择弹窗（从模板接口拉取）。
- 本地任务区支持轮询状态、同步、下载论文/任务书/开题。

3. 上游专业来源（关键）
- 专业数据优先读取 `hypz`：`pt=yylw`。
- 解析字段来源覆盖 `gonggong_cs/chake_pz/xiadan_pz/...` 等 JSON 字段。
- 若 hypz 未返回可用专业，回退内置默认专业库。

4. 下载与状态链路修复
- 任务轮询：`/api/lwxd/yylw/status`。
- 论文下载：优先本地结果 URL，回退 `/api/lwxd/yylw/download`。
- 任务书/开题下载：`/api/lwxd/yylw/paper-management/download`，并保留路径兜底。

# 关键文件
- `src/views/lwxd/yylw/index.vue`
- `src/views/lwxd/yylw/tabs/TabPaper.vue`
- `src/views/lwxd/yylw/tabs/paper/majorCatalog.ts`
- `src/views/lwxd/yylw/tabs/paper/outlineUtils.ts`
- `sql/lwxd-yylw-paper-tab-parity-20260404.sql`

# 验证
- 通过 ESLint（限定 yylw 相关文件）：
  - `src/views/lwxd/yylw/index.vue`
  - `src/views/lwxd/yylw/tabs/TabPaper.vue`
  - `src/views/lwxd/yylw/tabs/paper/majorCatalog.ts`
  - `src/views/lwxd/yylw/tabs/paper/outlineUtils.ts`

# 备注
- 论文写作 Tab 的价格显示由 `fetchYylwPrice + fetchHypzYylwServiceConfigs` 组合得出，兼容用户倍率。
- 如需与旧 PHP 完全一致的文案细节，可继续按“字段名/按钮流程/返回文案”逐项验收微调。
