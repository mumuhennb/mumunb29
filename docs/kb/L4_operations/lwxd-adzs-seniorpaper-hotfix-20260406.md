# LWXD ADZS 写作中心兼容性热修复（2026-04-06）

## 背景
- 页面：`/#/lwxd/adzs`
- 反馈问题：
1. 刷新即提示 `upstream_non_json`
2. “生成推荐题目”不可用
3. 大纲以 JSON 串展示，编辑体验差
4. 模板选择存在 ID 匹配与提交不稳定

## 根因
1. 页面 `onMounted` 并发预加载全部 tab 数据，任一上游接口异常即影响首屏。
2. 推荐题目接口与旧版 PHP 参数不一致（缺少 `researchText/titleType`），且返回 `titles[{title,abstract}]` 时前端解析不兼容。
3. 大纲回填直接 `JSON.stringify`，未做可编辑文本转换。
4. 模板 ID 链路大量使用 `Number(...)`，对字符串模板 ID 不兼容。
5. 后端 `paper/form-fields`、`paper/templates`、`titles` 在上游非 JSON 时直接抛错，缺少降级兜底。

## 变更清单
### 前端
- `src/views/lwxd/adzs/index.vue`
1. 首屏改为懒加载：仅初始化价格与写作中心核心数据；其他 tab 按切换加载。
2. 推荐题目请求补齐旧版参数：
   - `researchText`
   - `titleType`
   - 同时保留 `major/direction/keyword`
3. 推荐题目解析兼容：
   - `titles/rows/list/data/result/items`
   - 数组元素支持对象/字符串混合。
4. 大纲改为文本化编辑：
   - 上游结构化 `outline/outlines` -> 可编辑多行文本
   - 提交时支持 JSON 或多行文本自动解析。
5. 论文模板统一按字符串 ID 处理，避免数字强转导致选中/提交异常。

- `src/views/lwxd/adzs/tabs/TabWriteCenter.vue`
1. 模板卡片选中逻辑改为字符串 ID 比较。
2. 第 6 步模板校验改为“非空字符串”校验。

### 后端
- `backend/java/src/main/java/com/qingka/minimal/lwxd/adzs/service/impl/AdzsSvcImpl.java`
1. `generateTitles(...)`
   - 兼容接收 `researchText/titleType`
   - 上游失败时返回 fallback 推荐题目，不再直接抛错。
2. `paperFormFields(...)`
   - 上游失败时返回默认写作中心字段 schema（可用兜底）。
3. `paperTemplates(...)`
   - 上游失败时返回空列表兜底，不再直接抛错。
4. `submitPaperInternal(...)`、`generateWriteOutline(...)`、`submitWriteOrder(...)`
   - `template_id` 改为兼容字符串，避免仅数值 ID 才能提交。
5. 新增模板行规范化与封面 URL 归一化逻辑，提升模板展示稳定性。

## 验证
1. 前端静态检查：
```bash
pnpm exec eslint src/views/lwxd/adzs/index.vue src/views/lwxd/adzs/tabs/TabWriteCenter.vue src/api/lwxd/adzsapi.ts
```
2. 后端编译：
```bash
mvn -f backend/java/pom.xml -DskipTests compile
```

## 影响面
- 仅影响 `lwxd/adzs` 页面与对应后端服务。
- 不涉及表结构变更。
- 价格读取与扣费来源不变：`qingka_wangke_huoyuan.goods_pz.adzs_service_config`。

