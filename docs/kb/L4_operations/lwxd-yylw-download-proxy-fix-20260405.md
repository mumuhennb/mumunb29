# LWXD YYLW 2026-04-05 下载修复（对齐 PHP 代理下载）

## 问题
- 任务列表点击下载时，前端直接打开上游地址（如 `https://uuwrite.com/api/paper-management/...`）。
- 浏览器请求未携带上游登录态，返回 `{"detail":"未登录"}`，导致无法下载。

## PHP 对齐结论
- 旧版 `youyou_list.php` 采用本地代理下载：`ajax.php?act=download_file`，并非直连上游。
- Java 版本次按同思路改为“后端代理拉流 + 前端二进制下载”。

## 后端改动

### 1) 新增二进制下载能力
- 文件：`backend/java/src/main/java/com/qingka/minimal/lwxd/yylw/support/YylwGateway.java`
- 新增：
  - `downloadBinary(...)`
  - 直连模式二进制请求（自动处理 401 刷新 token 后重试）
  - 旧版 `ajax.php` 模式二进制请求
  - `BinaryResp` 结构体

### 2) 服务层新增文件代理接口
- 文件：
  - `backend/java/src/main/java/com/qingka/minimal/lwxd/yylw/service/YylwSvc.java`
  - `backend/java/src/main/java/com/qingka/minimal/lwxd/yylw/service/impl/YylwSvcImpl.java`
- 新增：
  - `downloadFile(uid, id, taskId, fileType)`
  - 返回 `FilePayload(bytes, fileName, contentType)`
- 逻辑：
  - 论文相关文件优先按 `paper-management` 规则解析下载源
  - 其他类型走通用下载
  - 后端实际拉取文件并回传
  - 自动解析 `Content-Disposition` 文件名，兜底生成文件名

### 3) 控制器新增下载流接口
- 文件：`backend/java/src/main/java/com/qingka/minimal/lwxd/yylw/YylwCtl.java`
- 新增：`POST /api/lwxd/yylw/download/file`
- 返回：二进制文件流 + `Content-Disposition`，错误时返回 JSON blob。

## 前端改动
- 文件：`src/views/lwxd/yylw/index.vue`
- 任务列表下载改为：
  - 调用 `POST /api/lwxd/yylw/download/file`（携带当前登录 token）
  - 接收 blob 后触发浏览器下载
  - 不再 `window.open` 上游 URL
- 论文附加下载（任务书/开题）同样走代理下载链路。

## 2026-04-05 补充修复（全入口统一）
- 问题补充：仍有多个 Tab 残留 `window.open(上游URL)`，导致部分“下载论文/下载任务书/下载开题”仍会触发上游未登录。
- 本次补齐文件：
  - `src/views/lwxd/yylw/tabs/TabPaper.vue`
  - `src/views/lwxd/yylw/tabs/TabManager.vue`
  - `src/views/lwxd/yylw/tabs/TabTaskbook.vue`
  - `src/views/lwxd/yylw/tabs/TabProposal.vue`
- 处理方式：
  - 统一复用 `index.vue` 中的 `downloadViaProxy`（通过 `store.downloadTaskFile` 注入）
  - 全部下载按钮改为调用本地 `POST /api/lwxd/yylw/download/file`
  - 移除 yylw 页面内所有 `window.open(...)` 下载分支

### 影响范围
- 任务列表卡片“下载论文/下载任务书/下载开题”
- 论文写作 Tab 内联记录下载
- 论文管理 Tab 单条下载与批量下载
- 任务书 Tab 记录下载
- 开题报告 Tab 记录下载

## 结果
- 规避了上游 `未登录` 的跨域直连问题。
- 下载链路行为与 PHP 版代理思路一致。

## 验证
- `pnpm -s eslint src/views/lwxd/yylw/index.vue`
- `mvn -q -DskipTests compile`

均通过。

## SQL 影响
- 本次为下载链路与接口逻辑修复，**无数据库结构变更**。
