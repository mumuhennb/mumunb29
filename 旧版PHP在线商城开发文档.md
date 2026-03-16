# 旧版 PHP 在线商城开发文档（逆向分析）

## 1. 分析范围

本次分析基于以下核心文件及其直接关联后端：

- `pear_7HMzL/shop/index.php`（前台下单与查单页面）
- `pear_7HMzL/shop/shop.php`（商户中心）
- `pear_7HMzL/shop/shopclass.php`（商品管理）
- `pear_7HMzL/shop/shoplog.php`（支付统计/补单）
- `pear_7HMzL/shop/shopshezhi.php`（管理员商城设置）
- `pear_7HMzL/apisub.php`（上述页面主要接口实现）

说明：`shop` 目录下未发现 `index3.php`，但 `shop.php` 模板切换逻辑存在对 `index3.php` 的引用。

---

## 2. 系统总体结构

商城由 3 层组成：

1. 前台用户下单层（`shop/index.php`）
- 无需登录，可通过 `yqm`（邀请码）或 `uid`（商户ID）识别商户。
- 支持：平台选择、查课、选课、支付、查单、同步、补刷。

2. 商户运营层（`shop.php` + `shopclass.php` + `shoplog.php`）
- 需登录。
- 支持：商户收款方式设置、商城链接生成、商品上下架/调价、订单统计、补单、提现申请。

3. 管理员配置层（`shopshezhi.php`）
- 仅 `uid=1` 可访问。
- 支持：平台代收配置、提现费率配置、提现审核、全局开关（部分功能存在实现缺口，见风险章节）。

---

## 3. 页面与功能解析

### 3.1 `shop/index.php`（前台下单）

核心模块：

- 顶部公告 + 下单/查单 Tab 切换
- 下单区：
  - 平台选择（服务选择）
  - 学校（可选）
  - 账号/密码
  - 查课（`shop_getcourses`）
  - 课程树勾选（按门数计费）
  - 支付方式弹窗 + 发起支付（`shop_pay`）
- 查单区：
  - 按账号查询订单（`shop_orders2`）
  - 同步进度（`shop_uporder`）
  - 补刷（`shop_bs`）

关键前端逻辑：

- `buildParams()` 自动透传 `yqm/uid` 给接口。
- `safeHtmlWithBrOnly()` 只允许 `<br>` 换行，其他标签全部转义。
- `unitPrice * 勾选课程数` 实时计算应付金额。
- 支付前强制要求：平台、账号、密码、至少一门课程、支付方式。

---

### 3.2 `shop/shop.php`（商户中心）

核心模块：

- 顶部统计卡：
  - 可提现余额
  - 已上架数
  - 今日订单
  - 总订单
- 基础设置：
  - 收款方式：平台代收(`isdf=0`) / 自行收款(`isdf=1`)
  - 前台公告
  - 平台代收时：提现支付宝账号
  - 自行收款时：支付URL、商户ID、商户KEY、支付方式
  - 支付配置可达性测试（`test_pay`）
- 商城配置：
  - 模板选择（1/2）
  - 邀请码刷新（`yqm`）
  - 自动识别当前域名
  - 商城链接、复制、二维码下载、预览
- 提现申请（`submit_withdraw`）：
  - 计算手续费与到账金额
  - 提现方式：站内余额 / 支付宝
  - 金额校验、最低提现校验、余额校验

解锁门槛逻辑：

- 页面读取 `pear_shop_config.shop_unlock_min_balance`。
- 商户余额低于门槛时显示全屏遮罩，限制使用商城功能。

---

### 3.3 `shop/shopclass.php`（商品管理 / 上下架）

核心模块：

- 商品列表（所有课程+商户覆盖配置）
- 筛选：关键词、分类
- 单项操作：
  - 上下架开关（`setiprice`）
  - 编辑名称/售价/排序（`setiprice`）
- 批量操作：
  - 批量上架（`batch_update_status`）
  - 批量下架（`batch_update_status`）
  - 批量提价（`batch_increase_price`）
  - 恢复初始（删除商户个性化配置，`restore_initial_price`）

商品价格来源：

- 默认成本价由 `pear_class.price` + 商户加价系数 `addprice` 计算。
- 如存在 `pear_shop_shangpin.price`，优先使用该售价。

---

### 3.4 `shop/shoplog.php`（支付统计）

核心模块：

- 顶部统计：订单总数、今日订单、支付总额、收入总额。
- 列表接口：`payment_stats_list`
- 支持按状态、下单账号搜索。
- 对 `pending/failed` 订单显示“补单”按钮，调用 `manual_complete`。
- 管理员（uid=1）可见更多字段（商户UID、错误信息等）。

---

### 3.5 `shop/shopshezhi.php`（管理员中心）

模块：

- 平台代收配置（写 `pear_shop_config`）
- 提现配置（费率、最低额）
- 提现审核（列表 + 通过/拒绝）
- 全局开关（商户中心解锁门槛）

前端调用：

- `admin_shop_config_get`
- `admin_shop_config_save`
- `admin_withdraw_list`
- `admin_withdraw_process`
- `test_pay`
- `admin_withdraw_stats`（当前后端未实现，详见风险）

---

## 4. 模板逻辑

模板来源于 `shop.php` 中 `template` 字段：

- `template=1` -> `shop/index.php?yqm=...`
- `template=2` -> `shop/index3.php?yqm=...`

现状：

- `shop/index3.php` 文件不存在，模板2链接会失效（404）。

---

## 5. 接口清单（`/apisub.php`）

### 5.1 前台公开相关（基于 `publicActs`）

- `shop_getmsgandclass`：获取商户公告、可售平台、支付方式。
- `shop_getcourses`：查课，返回课程列表（含 `hasId`）。
- `shop_pay`：创建支付单/商城订单/对接订单，返回 `pay_url`。
- `shop_repay`：重置订单状态并重新支付。
- `shop_serve`：查询支付状态（`paid/failed/pending`）。
- `shop_orders`：旧查单接口（按 `pear_shop_order`）。
- `shop_epay_jump`：生成并输出易支付表单。
- `shop_epay_notify`：支付异步回调（核心结算）。
- `shop_epay_return`：支付同步回跳（兜底结算+成功页）。

### 5.2 商户中心相关（需登录）

- `edit_merchant`：保存商户商城配置。
- `yqm`：重置邀请码。
- `get_shop_stats`：商户统计。
- `submit_withdraw`：提交提现申请。

商品管理：

- `get_categories_no45`
- `pro_prolist`
- `setiprice`
- `batch_update_status`
- `batch_increase_price`
- `restore_initial_price`

订单统计：

- `payment_stats_list`
- `manual_complete`

### 5.3 管理员相关（uid=1）

- `admin_shop_config_get`
- `admin_shop_config_save`
- `admin_withdraw_list`
- `admin_withdraw_process`

前端引用但后端缺失：

- `admin_withdraw_stats`

---

## 6. 关键业务逻辑

### 6.1 下单逻辑（前台）

1. `shop_getmsgandclass` 拉取商户可售服务和支付方式。
2. 用户选服务并输入账号密码。
3. `shop_getcourses` 调用对接查课，返回可勾选课程。
4. 用户勾选课程后点击支付。
5. `shop_pay`：
   - 校验支付配置与支付方式可用性。
   - 计算价格（售价、成本价、总价）。
   - 写入：
     - `pear_pay`（支付单）
     - `pear_shop_order`（商城订单）
     - `pear_order`（每门课程一条对接订单，`remarks=SHOP_PAY=订单号`）
   - 返回 `pay_url`（`shop_epay_jump`）。

---

### 6.2 支付逻辑

#### 支付跳转（`shop_epay_jump`）

- 读取订单和支付配置（平台代收或商户自收）。
- 加载 `epay/epay/submit.class.php` 组装支付表单并直接输出 HTML。

#### 异步回调（`shop_epay_notify`）

- 验签通过后，事务内处理：
  - 校验金额一致性。
  - 更新 `pear_pay` 为成功。
  - 更新 `pear_shop_order`：
    - 自收：扣商户余额（`pear_user.money`），成功后 `final_income=0`
    - 代收：入商户钱包 `pear_shop_qianbao.withdrawable/total_income`
  - 更新 `pear_order` 从“待支付”到“待处理/等待对接”。

#### 同步回跳（`shop_epay_return`）

- 与异步类似，做签名校验和兜底结算。
- 输出“支付成功”页面并给出返回商城链接。

---

### 6.3 上架/调价逻辑

- 商品主数据来自 `pear_class`。
- `pear_shop_shangpin` 作为商户覆盖层：
  - 覆盖商品名、售价、排序、状态。
  - 不存在时可按默认成本价自动插入。
- 批量上/下架使用 `INSERT ... ON DUPLICATE KEY UPDATE`，对未配置商品自动建覆盖记录。
- “恢复初始”直接删除该商户 `pear_shop_shangpin` 全部记录。

---

### 6.4 订单补单逻辑

- `manual_complete`：面向 `pear_shop_order` 进行人工补单结算。
- 会复用支付成功后的结算路径：
  - 自收模式：扣商户余额
  - 代收模式：入商户钱包
  - 更新 `pear_pay`、`pear_shop_order`、`pear_order`

---

### 6.5 提现逻辑

#### 商户提交（`submit_withdraw`）

- 校验最低提现金额、余额、提现方式。
- 计算手续费和到账金额。
- 事务内：
  - `pear_shop_qianbao.withdrawable -= amount`
  - `pear_shop_qianbao.frozen += amount`
  - 插入 `pear_shop_tixan`（`status=0`）

#### 管理员审核（`admin_withdraw_process`）

- `approve`：减少冻结金额，提现单置完成。
- `reject`：回滚可提现与冻结金额，提现单置拒绝。

注：当前实现中 `approve/reject` 对 `pear_user.money` 的处理存在明显逻辑歧义（见风险章节）。

---

## 7. 主要数据表职责

- `pear_shop_shezhi`：商户商城配置（公告、收款模式、支付参数、模板等）
- `pear_shop_config`：平台全局配置（平台代收支付参数、提现参数等）
- `pear_shop_shangpin`：商户商品覆盖配置（上架、价格、排序、名称）
- `pear_shop_order`：商城层订单（支付与结算状态）
- `pear_pay`：支付单
- `pear_order`：课程级对接执行单（进度、状态、补刷、同步）
- `pear_shop_qianbao`：商户钱包（可提现、冻结、累计收入）
- `pear_shop_tixan`：提现申请与审核记录
- `pear_user`：用户余额、邀请码、费率等
- `pear_class`：课程主档
- `pear_mijia`：商户对课程的额外调价规则
- `pear_fenlei`：课程分类

---

## 8. 状态模型

### 8.1 `pear_shop_order.status`

- `pending`：待支付/处理中
- `completed`：已完成
- `failed`：失败（如商户余额不足、金额不一致等）

### 8.2 `pear_pay.status`

- `0`：未支付
- `1`：已支付

### 8.3 `pear_shop_tixan.status`

- `0`：待处理
- `1`：已完成
- `2`：已拒绝

### 8.4 `pear_order.status`（业务执行层）

常见值：

- `待支付`
- `待处理`
- `进行中`
- `补刷失败`
- `失败`

---

## 9. 样式与前端实现特点

- UI框架：`layui + pear.css`
- 各页面均内嵌大量页面级 CSS，整体视觉统一（圆角卡片、浅灰背景、移动端断点）
- `index.php` 使用 tree 组件渲染课程树并支持父子勾选联动
- 风格偏“后台管理+业务表单”范式，几乎无组件化拆分
- 文案与注释存在编码异常（疑似历史文件编码转换导致），但核心代码结构可读

---

## 10. 当前实现的关键问题与风险

1. 管理员统计接口缺失
- `shopshezhi.php` 调用 `admin_withdraw_stats`，`apisub.php` 无该 `case`。
- 影响：页面顶部“待审核提现/冻结金额/今日提现”统计无法正常加载。

2. 全局开关保存不生效
- `shopshezhi.php` 提交 `shop_unlock_min_balance`。
- `admin_shop_config_save` 白名单未包含该键。
- `admin_shop_config_get` 也未返回该键。
- 影响：解锁门槛配置页保存后不生效，商户中心仍读旧值/默认值。

3. 模板2实际不可用
- `shop.php` 模板2跳转 `shop/index3.php`，文件不存在。

4. 前台查单/同步/补刷接口权限冲突
- `index.php` 调用 `shop_orders2/shop_uporder/shop_bs`。
- 但这3个 `act` 未在 `publicActs` 中，按当前后端逻辑需登录。
- 影响：公开商城页上的查单/同步/补刷在未登录场景可能直接被拦截。

5. 提现审核逻辑存在资金口径风险
- `admin_withdraw_process` 的 `approve` 分支无论提现类型都给 `pear_user.money += netAmount`。
- `reject` 分支在 `type=local` 时会扣减 `pear_user.money/zcz`。
- 与“提现到支付宝/站内余额”的业务语义不完全一致，存在误加/误减风险。

6. 敏感信息存储与日志暴露
- 账号密码明文进入 `pear_shop_order`/`pear_order`，且日志含账号密码。
- 存在合规和安全风险。

7. 接口返回码规范不统一
- 同类成功返回存在 `code=0`、`code=1`、`code=200` 混用。
- 增加前端适配复杂度，易引发误判。

---

## 11. 推荐改造顺序（落地优先级）

1. 先修“断功能”：
- 补齐 `admin_withdraw_stats`
- 打通 `shop_unlock_min_balance` 的读写
- 处理模板2文件缺失（补文件或禁用选项）

2. 再修“资金正确性”：
- 明确 `local/alipay` 提现语义
- 重写 `admin_withdraw_process` 对 `pear_user.money/zcz` 的增减规则
- 为提现审核增加可追溯流水字段

3. 再修“前台可用性”：
- 明确 `shop_orders2/shop_uporder/shop_bs` 是否允许公开访问
- 若允许，加入 `publicActs` 并强化 `yqm/uid + 订单归属`校验

4. 最后做“工程化”：
- 统一返回码协议
- 拆分页面内联 JS/CSS
- 敏感字段脱敏与日志治理

---

## 12. 结论

该旧版商城已具备完整链路：商品上架 -> 查课下单 -> 支付结算 -> 执行对接 -> 查单/补刷 -> 商户提现 -> 管理员审核。  
但当前实现存在多处“页面已做、后端未闭环”与“资金逻辑口径不一致”的问题。建议先修复接口闭环与资金正确性，再进行模板与工程化升级。


