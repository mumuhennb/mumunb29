# LWXD YYLW 2026-04-05 二次收敛（模板管理表格化 + 三Tab记录区下沉）

## 本次目标
- 模板管理仅保留表格视图，不再常驻展示 JSON 大文本。
- 论文写作、文献综述、答辩PPT 三个 tab 的“生成记录/任务记录”统一下沉到页面底部“任务列表”。

## 具体改动

### 1) 模板管理
- 文件：`src/views/lwxd/yylw/tabs/TabManager.vue`
- 移除模板管理页内 JSON 结果展示区域。
- 保留模板表格 + 分页作为唯一主视图。

### 2) 三个业务 Tab 去重
- 文件：
  - `src/views/lwxd/yylw/tabs/TabPaper.vue`
  - `src/views/lwxd/yylw/tabs/TabLiterature.vue`
  - `src/views/lwxd/yylw/tabs/TabPpt.vue`
- 文献综述、答辩PPT：移除“生成记录”卡片与相关操作逻辑。
- 论文写作：内联“生成任务”卡片默认关闭（不再展示，统一走底部任务列表）。

### 3) 提交后自动对焦到底部任务列表
- 文件：`src/views/lwxd/yylw/index.vue`
- 新增 `focusTaskListByType(taskType)`，提交成功后自动：
  - 设置 `query.taskType` 为当前业务类型
  - 清空 `query.status/query.keyword`
  - 重置到第一页并刷新列表
- 成功文案统一提示“请在底部任务列表查看进度”。

### 4) 论文写作 Tab 与统一列表联动
- 文件：`src/views/lwxd/yylw/tabs/TabPaper.vue`
- 提交论文订单成功后，不再依赖内联任务区刷新，直接调用 `focusTaskListByType('paper')` 对焦底部任务列表。

## 验证
- `pnpm -s prettier --write src/views/lwxd/yylw/tabs/TabPaper.vue src/views/lwxd/yylw/tabs/TabLiterature.vue src/views/lwxd/yylw/tabs/TabPpt.vue src/views/lwxd/yylw/tabs/TabManager.vue src/views/lwxd/yylw/index.vue`
- `pnpm -s eslint src/views/lwxd/yylw/tabs/TabPaper.vue src/views/lwxd/yylw/tabs/TabLiterature.vue src/views/lwxd/yylw/tabs/TabPpt.vue src/views/lwxd/yylw/tabs/TabManager.vue src/views/lwxd/yylw/index.vue`

均通过。

## SQL影响
- 本次为前端交互与页面结构收敛，**无数据库结构变更**。
