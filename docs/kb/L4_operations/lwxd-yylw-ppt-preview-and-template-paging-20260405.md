# LWXD YYLW 2026-04-05 修复记录（PPT模板预览401 + Tab去重 + 模板管理防卡死）

## 1. 问题背景
- 答辩PPT模板图请求出现 `401 Unauthorized`，典型地址为 `http://localhost:3006/api/ppt/template-preview/template_13.jpg`。
- 答辩PPT页存在重复流程（“上传并生成任务”与“大纲与生成”双流程并存），与 PHP 旧版流程不一致。
- 论文管理 -> 模板管理在模板量较大时容易卡顿。

## 2. 本次修复

### 2.1 后端：PPT模板预览 URL 归一化
- 文件：`backend/java/src/main/java/com/qingka/minimal/lwxd/yylw/service/impl/YylwSvcImpl.java`
- 在 `listPptTemplates` 中统一调用 `normalizePptPreviewUrl(...)`：
  - 支持 `preview/preview_url/cover/cover_url` 多字段回填。
  - 相对路径自动转绝对路径。
  - 无预览时按模板ID兜底 `/api/ppt/template-preview/{id}.jpg`。
  - 当预览 URL 指向本地 `localhost/127.0.0.1/[::1]` 时，自动切到公开预览域名 `https://uuwrite.com/api/ppt/template-preview/{id}.jpg`，避免 `<img>` 请求命中本地鉴权导致 401。

### 2.2 前端：答辩PPT Tab 去重（对齐单流程）
- 文件：`src/views/lwxd/yylw/tabs/TabPpt.vue`
- 移除“`大纲与生成`”整块及相关逻辑（`updateOutline/generatePpt/applyRecord`）。
- 页面保留并强化为单流程：
  - 模板选择
  - 文档上传
  - 上传并生成任务
  - 记录列表（同步/下载/删除）
- 补充“当前任务ID”只读显示。
- 前端增加预览 URL 容错：若拿到本地模板预览地址，也会转换为 `uuwrite.com` 预览地址。

### 2.3 前端：模板管理分页 + 轻量缓存
- 文件：
  - `src/views/lwxd/yylw/tabs/TabManager.vue`
  - `src/views/lwxd/yylw/index.vue`
- 变更：
  - 模板管理列表增加分页（页码/每页条数）。
  - `index.vue` 的模板缓存改为“轻量字段缓存”（不再保留大对象配置字段用于表格渲染）。
  - 操作结果区仅展示前 120 条摘要，避免大体量 JSON 导致卡顿。

## 3. 验证结果
- `pnpm -s prettier --write src/views/lwxd/yylw/tabs/TabPpt.vue src/views/lwxd/yylw/tabs/TabManager.vue src/views/lwxd/yylw/index.vue`
- `pnpm -s eslint src/views/lwxd/yylw/tabs/TabPpt.vue src/views/lwxd/yylw/tabs/TabManager.vue src/views/lwxd/yylw/index.vue`
- `mvn -q -DskipTests compile`（目录：`backend/java`）

以上命令均通过。

## 4. SQL 影响
- 本次为前后端逻辑修复与渲染性能优化，**无新增表结构/字段变更**。
