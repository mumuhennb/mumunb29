# shop.php复刻开发文档

## 1. 对应旧文件
- 旧文件：`D:\29wkxm\art-design-pro\pear_7HMzL\shop\shop.php`
- 作用：商户中心页面（配置、链接、统计、提现）

## 2. 页面模块拆分（按旧版 UI）
### 2.1 顶部统计卡
- 可提现余额
- 已上架商品数
- 今日订单数
- 总订单数
- 旧版调用：`/apisub.php?act=get_shop_stats`

### 2.2 基础设置卡
- 收款模式 `isdf`：
  - `0` 平台代收
  - `1` 自行收款
- 前台公告 `shopmsg`
- 平台代收时显示：提现账号 `txaccount`
- 自行收款时显示：
  - `codepay_url`
  - `codepay_id`
  - `codepay_key`
  - `payment_methods[]`（wxpay/alipay/qqpay）
- 保存按钮旧版接口：`act=edit_merchant`
- 测试支付旧版接口：`act=test_pay`

### 2.3 商城配置卡
- 模板选择 `template`（1/2）
- 邀请码 `yqm`（可重置）
- 自动识别域名 `currentHost`
- 商城链接实时生成
- 链接复制、预览、二维码下载
- 邀请码重置旧版接口：`act=yqm`

### 2.4 提现弹窗
- 入口按钮：`#withdraw-btn`
- 输入提现金额 `money`
- 提现方式：
  - `local`（站内余额）
  - `alipay`（支付宝）
- 实时手续费和到账金额计算（费率读取全局配置）
- 提交旧版接口：`/apisub.php?act=submit_withdraw`

## 3. 旧版字段到新项目映射
### 3.1 商户配置
- 旧表：`pear_shop_shezhi`
- 新表：`qingka_wangke_shop_shezhi`
- 建议字段映射：
  - `uid` -> `uid`
  - `shopmsg` -> `shop_notice`
  - `isdf` -> `settle_mode`（0/1 映射 platform/merchant）
  - `txaccount` -> `tx_account`
  - `codepay_url` -> `pay_api_url`
  - `codepay_id` -> `pay_pid`
  - `codepay_key` -> `pay_key`
  - `payment_methods` -> `pay_methods`
  - `template` -> `template`
  - `yqm`（邀请码）-> `yqm`

### 3.2 钱包与提现
- 旧钱包：`pear_shop_qianbao`
- 新钱包：`qingka_wangke_shop_wallet`
- 旧提现：`pear_shop_tixan`
- 新提现：`qingka_wangke_shop_withdraw`

### 3.3 全局配置
- 旧：`pear_shop_config`（v=>k）
- 新：`qingka_wangke_config`
- 本页依赖键：
  - `shop_unlock_min_balance`
  - `withdraw_fee_rate`
  - `withdraw_min_amount`
  - `withdraw_max_amount`
  - `withdraw_enabled`
  - `platform_pay_apiurl/platform_pay_pid/platform_pay_key/platform_payment_methods`

## 4. 本页复刻接口（建议）
### 4.1 商户中心接口
- `GET /api/zxcz/zxsc/config`
  - 返回当前商户配置 + 钱包 + 基础统计 + 全局提现配置
- `POST /api/zxcz/zxsc/config/save`
  - 保存收款模式、公告、模板、支付配置、提现账号
- `POST /api/zxcz/zxsc/test-pay`
  - 测试支付配置可用性
- `POST /api/zxcz/zxsc/yqm/reset`
  - 重新生成邀请码
- `GET /api/zxcz/zxsc/stats`
  - 获取统计卡实时数据

### 4.2 提现接口
- `POST /api/zxcz/zxsc/withdraw/submit`
  - 参数：`money`、`type`、`account`
  - 校验：余额、最低提现、开关状态、账户合法性
- `GET /api/zxcz/zxsc/withdraw/list`（可选）
  - 商户查看自身提现申请记录

## 5. 前端实现建议（按现有项目风格）
- 页面文件：`src/views/zxcz/zxsc/index.vue`
- API 文件：`src/api/zxcz/zxscapi.ts`
- 组件建议：
  - 统计卡：`ElCard + ElRow + ElCol`
  - 配置表单：`ElForm`
  - 提现弹窗：`ElDialog`
- 行为保持与旧版一致：
  - `isdf` 切换时动态显示不同配置块
  - 提现弹窗实时计算手续费
  - 模板切换实时刷新商城链接

## 6. 业务规则（复刻重点）
- 平台代收模式必须填写 `tx_account`。
- 自行收款模式必须填写支付三元组（url/pid/key）且至少一种支付方式。
- 提现金额必须：
  - 大于 0
  - 不超过 `withdrawable`
  - 不低于 `withdraw_min_amount`
- 提现申请入库后需冻结金额：
  - `withdrawable -= amount`
  - `frozen += amount`

## 7. 风险点与修复建议
- 旧版模板2会拼接 `index3.php`，文件可能不存在。
  - 新版建议模板2指向真实存在路由，或仅保留模板1。
- 旧版密码、密钥字段明文。
  - 新版建议密钥加密存储，密码字段脱敏显示。
- 旧版 `execCommand('copy')` 兼容性差。
  - 新版使用 `navigator.clipboard.writeText`。

## 8. 开发顺序（仅针对 shop.php 复刻）
1. 先完成 `GET /config` + 页面静态绑定。
2. 完成 `POST /config/save` 与表单校验。
3. 完成 `POST /yqm/reset`、商城链接和二维码逻辑。
4. 完成 `POST /withdraw/submit` 及钱包冻结事务。
5. 最后接入统计刷新和测试支付接口。
