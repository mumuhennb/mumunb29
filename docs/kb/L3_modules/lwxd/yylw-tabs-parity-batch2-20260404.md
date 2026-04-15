# LWXD/YYLW 剩余 7 个 Tab PHP 1:1 对齐落地（2026-04-04）

## 背景
- 目标页面：`/lwxd/yylw`
- 本次范围：
  - 智能降重
  - 论文排版
  - 任务书
  - 开题报告
  - 文献综述
  - 答辩PPT
  - 论文管理
- 对齐原则：参考旧 PHP 单页流程，优先对齐字段、按钮路径、状态文案和可操作性。

## 本次改动
- 父页能力补齐：`src/views/lwxd/yylw/index.vue`
  - 新增并透传公共状态与动作：`submitting`、`handleSubmitCurrent`、`uploadFiles`、`clearUploadFile`、`priceInfo`、`formatMoney`
  - 表单结构补齐：
    - `rewriteForm.platform`
    - `taskbookForm.mode`
    - `proposalForm.mode`
    - `literatureForm.selected_literature`
  - 提交前校验增强：
    - 降重/润色文本字数 100-3000
    - 润色必须填写要求
    - 任务书/开题按 `mode` 区分标题模式与文件模式
    - 文献综述提交前校验关键词

- 后端参数透传补齐：`backend/java/src/main/java/com/qingka/minimal/lwxd/yylw/service/impl/YylwSvcImpl.java`
  - `submitRewrite` / `submitRewriteDocument` 新增 `platform` 透传到上游，匹配旧 PHP 的平台选择逻辑

- 7 个 Tab 重写：
  - `src/views/lwxd/yylw/tabs/TabDedup.vue`
  - `src/views/lwxd/yylw/tabs/TabFormat.vue`
  - `src/views/lwxd/yylw/tabs/TabTaskbook.vue`
  - `src/views/lwxd/yylw/tabs/TabProposal.vue`
  - `src/views/lwxd/yylw/tabs/TabLiterature.vue`
  - `src/views/lwxd/yylw/tabs/TabPpt.vue`
  - `src/views/lwxd/yylw/tabs/TabManager.vue`

## 对齐点（按功能区）

### 1) 智能降重
- 增加降重模式卡：`降重复率 / 降AIGC / 双降`
- 支持平台切换：`知网 / 维普 / 格子达 / Paper 系列`
- 支持文本/文档双模式
- 增加辅助工具：字数解析、开题解析（并回填）

### 2) 论文排版
- 支持文档上传 + 模板模式（通用模板/自定义模板）
- 支持模板下拉选择
- 增加费用展示与本地提交按钮

### 3) 任务书
- 支持标题生成/文件生成双模式
- 同页提供生成记录：刷新、同步、下载、删除

### 4) 开题报告
- 支持标题生成/文件生成双模式
- 同页提供生成记录：刷新、同步、下载、删除

### 5) 文献综述
- 支持关键词搜索文献
- 支持选择文献（可粘贴追加）
- 提交时回填 `selected_literature`
- 同页提供生成记录：刷新、同步、下载、删除

### 6) 答辩PPT
- 支持上传文档 + 模板选择
- 支持任务ID/大纲 JSON 编辑
- 支持“更新大纲”“生成 PPT”
- 同页提供生成记录：刷新、同步、载入编辑区、下载、删除

### 7) 论文管理
- 从“纯 JSON 面板”升级为“可操作表格”
- 支持查询、状态过滤、关键词过滤、批量下载
- 行级支持：同步、下载论文、附加操作（生成/状态/下载任务书与开题）、删除
- 保留历史查询与模板管理分区

## 验证
- 格式化：`prettier` 已执行
- 局部 lint：`eslint src/views/lwxd/yylw --ext .vue,.ts` 通过
- 全量 typecheck：受仓库已有预览文件影响（`hypz/index.gb18030.preview.vue` 等），非本次改动引入
