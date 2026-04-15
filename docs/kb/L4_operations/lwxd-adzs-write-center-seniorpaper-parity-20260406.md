# LWXD ADZS 写作中心（seniorpaper.php）首批复刻 - 2026-04-06

## 本次范围
- 页面：`/lwxd/adzs`。
- 按用户要求先完成“写作中心”单页流程复刻（7 步）。
- 删除顶部状态卡片与底部结果卡片。

## 前端改造
- `src/views/lwxd/adzs/index.vue`
  - 移除顶部“上游状态/余额/goods_pz提示”卡片。
  - 移除底部“结果面板”卡片。
  - 扩展 ADZS 页面 store，新增写作中心 7 步状态与数据：
    - 步骤状态、题目推荐状态
    - 动态表单字段与表单值
    - 论文模板（公共/私有）查询状态
    - 文献检索结果与选择
    - 图表资源、文献资源、模板、服务勾选到下单参数的统一映射
- `src/views/lwxd/adzs/tabs/TabWriteCenter.vue`
  - 重写为单页 7 步流程：
    1. 输入标题（含智能推荐）
    2. 完善信息（动态字段渲染）
    3. 图表资源
    4. 文献资源
    5. 编辑大纲
    6. 选择模板（公共/私有）
    7. 选择服务并提交
  - 保留与现有 ADZS 接口联动，不把代码塞到单文件 index。

## 后端改造
- `backend/java/src/main/java/com/qingka/minimal/lwxd/adzs/AdzsCtl.java`
- `backend/java/src/main/java/com/qingka/minimal/lwxd/adzs/service/AdzsSvc.java`
- `backend/java/src/main/java/com/qingka/minimal/lwxd/adzs/service/impl/AdzsSvcImpl.java`

新增接口：
- `GET /api/lwxd/adzs/paper/form-fields`
  - 对接上游：`/tokenapi/paper/formFields`（含兼容 fallback）。
- `GET /api/lwxd/adzs/paper/templates?type=public|private&page=1&name=...`
  - 对接上游：`/tokenapi/paper/templates`。

## API SDK 改造
- `src/api/lwxd/adzsapi.ts`
  - 新增：`fetchAdzsPaperFormFields`
  - 新增：`fetchAdzsPaperTemplates`

## 验证
- 前端：
  - `pnpm exec eslint src/views/lwxd/adzs/index.vue src/views/lwxd/adzs/tabs/TabWriteCenter.vue src/api/lwxd/adzsapi.ts`
- 后端：
  - `mvn -f backend/java/pom.xml -DskipTests compile`

## 数据库
- 本次为前后端逻辑与页面重构，不涉及表结构变更。
- 价格仍统一读取 `qingka_wangke_huoyuan.goods_pz.adzs_service_config`。
