# LWXD YYLW 2026-04-05 三次收敛（去顶部头部 + 任务列表操作增强）

## 目标
- 去掉 `/#/lwxd/yylw` 顶部“优优论文全功能单页 + 余额”头部，直接显示业务 Tab。
- 修复并增强底部“任务列表”操作列，重点修复下载不可用问题。

## 变更内容

### 1) 页面结构
- 文件：`src/views/lwxd/yylw/index.vue`
- 移除顶部主卡片头部展示（标题、余额），页面进入即显示 Tabs。
- 同时移除该区域对应的提交按钮块（历史遗留，原本即不展示）。

### 2) 任务列表操作列升级
- 文件：`src/views/lwxd/yylw/index.vue`
- 操作列从基础 `同步/详情/下载/删除` 升级为：
  - 基础：`同步`、`详情`、`下载`、`删除`
  - 论文任务专属：新增 `附加操作` 下拉
    - 生成任务书
    - 任务书状态
    - 下载任务书
    - 生成开题
    - 开题状态
    - 下载开题

### 3) 下载修复（核心）
- 下载改为多级兜底策略：
  1. 论文任务优先走 `paper-management/download(fileType=paper)`
  2. 再走通用 `yylw/download`
  3. 仍无结果则先 `status` 同步后重试 `download`
  4. 最后回退到列表已有 `resultUrl/result_url`
- 目的：减少因上游状态未刷新或下载地址生成延迟造成的“下载不可用”。

## 校验
- `pnpm -s prettier --write src/views/lwxd/yylw/index.vue`
- `pnpm -s eslint src/views/lwxd/yylw/index.vue src/views/lwxd/yylw/tabs/TabManager.vue src/views/lwxd/yylw/tabs/TabPpt.vue src/views/lwxd/yylw/tabs/TabLiterature.vue src/views/lwxd/yylw/tabs/TabPaper.vue`

均通过。

## SQL影响
- 本次仅前端页面结构和交互逻辑调整，**无数据库结构变更**。
