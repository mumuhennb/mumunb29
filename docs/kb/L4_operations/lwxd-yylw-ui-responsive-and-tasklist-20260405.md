# LWXD YYLW 2026-04-05 UI 与任务列表优化

## 目标
- 修复 `/#/lwxd/yylw` 上传控件“纯文字不易识别”的体验问题。
- 提升全页在电脑/平板/手机的自适应布局。
- 优化答辩PPT模板选择弹窗的尺寸、位置和视觉层次。
- 调整任务列表卡片：新增管理员可见 `UID` 列、状态中文化、操作列前置且取消固定。

## 改动摘要
- 文件：`src/views/lwxd/yylw/index.vue`
  - 任务列表列顺序调整：`操作` 列前置，移除 `fixed="right"`。
  - 新增 `UID` 列，仅 `R_SUPER / R_ADMIN`（兼容 `SUPER / ADMIN`）可见。
  - 状态列统一中文映射（排队中/处理中/已完成/失败/已取消）。
  - 增加全局 `:deep(.file-row input[type='file'])` 样式，按钮化上传控件。
  - 增加移动端表单、卡片、弹窗响应式规则。
- 文件：`src/views/lwxd/yylw/tabs/TabPpt.vue`
  - 模板弹窗升级：宽度改为 `min(1180px, 94vw)`，顶部间距 `top=4vh`。
  - 手机端自动 `fullscreen`，并监听窗口变化自适应。
  - 增强弹窗头/体/尾样式和模板卡片网格响应式（3/2/1列）。
- 文件：
  - `src/views/lwxd/yylw/tabs/TabPaper.vue`
  - `src/views/lwxd/yylw/tabs/TabDedup.vue`
  - `src/views/lwxd/yylw/tabs/TabFormat.vue`
  - `src/views/lwxd/yylw/tabs/TabTaskbook.vue`
  - `src/views/lwxd/yylw/tabs/TabProposal.vue`
  - `src/views/lwxd/yylw/tabs/TabLiterature.vue`
  - `src/views/lwxd/yylw/tabs/TabManager.vue`
  - 补齐移动端布局细节（标题行、按钮区、inline 表单折行）。

## 验证
- `pnpm -s prettier --write`（上述相关文件）
- `pnpm -s eslint`（上述相关文件）
- 均通过。

## SQL 影响
- 本次仅前端交互与展示优化，**无数据库结构与数据变更**。
