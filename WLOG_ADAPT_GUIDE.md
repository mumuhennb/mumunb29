# WLOG（recordAction）操作日志适配指南

## 1. 文档目标

本文基于当前仓库实际代码，梳理 `wlog`（别名 `recordAction`）在以下场景的实现与使用逻辑：

- 登录
- 注册
- 重置密码（忘记密码）
- `http://localhost:3006/#/wkgl/ljxd`（立即下单页）的查课/下单链路

并给出可直接复用到“其他页面”的接入规范、样式约定、参考案例。

## 2. 核心函数说明（你要复用的就是它）

核心文件：`backend/java/src/main/java/com/qingka/minimal/service/WangkeLogSvc.java`

关键方法：

- `wlog(Integer uid, String type, String text, String money)`（第49行）
- `recordAction(Integer uid, String type, String text, String money)`（第53行）
- `wlog(Integer uid, String type, String text, String money, HttpServletRequest request)`（第57行）

### 2.1 三个方法的关系

```java
public void wlog(Integer uid, String type, String text, String money) {
  wlog(uid, type, text, money, currentRequest());
}

public void recordAction(Integer uid, String type, String text, String money) {
  wlog(uid, type, text, money);
}
```

结论：

- `recordAction` 只是语义别名，行为与 `wlog` 完全一致。
- 默认会尝试从 `RequestContextHolder` 里取当前请求对象。

### 2.2 `wlog` 落库逻辑（第57行）

执行顺序：

1. `uid == null` 时强制记为 `0`
2. 解析客户端 IP（`resolveClientIp`，第80行）
3. 查询用户当前余额并写入 `smoney`（`queryUserMoney`，第218行）
4. 用 IP 调 `ipapi.co` 解析地理信息（`resolveLocation`，第237行）
5. 插入表 `qingka_wangke_log`

SQL（第64行）：

```sql
INSERT INTO qingka_wangke_log(uid,`type`,`text`,money,smoney,ip,city,address,addtime)
VALUES(?,?,?,?,?,?,?,?,?)
```

### 2.3 失败处理策略（非常关键）

- `wlog` 自身 `try-catch` 吞异常，不中断主业务（第76行 `skip wlog insert`）。
- 这意味着“日志失败不会让业务失败”，适合在关键交易路径安全落地。

### 2.4 字段语义

- `uid`：操作归属用户；未知用户建议传 `0`
- `type`：动作类型（用于列表筛选/样式）
- `text`：动作详情（建议短句，可检索）
- `money`：本次余额变化（字符串，`-0.50` / `+10` / `0`）
- `smoney`：日志写入时查询到的用户余额快照
- `ip/city/address`：IP + 地理信息
- `addtime`：日志时间

## 3. 当前项目里的真实调用链路

## 3.1 登录（/api/auth/login）

文件：`backend/java/src/main/java/com/qingka/minimal/service/AuthSvc.java`

调用点：

- 第82行：账号不存在 -> `登录失败：账号不存在 [xxx]`，`uid=0`
- 第90行：密码错误 -> `登录失败：密码错误`，`uid=当前用户uid`
- 第105行：登录成功 -> `登录成功`，`uid=当前用户uid`

接口入口：`backend/java/src/main/java/com/qingka/minimal/controller/AuthCtl.java` 第23行。

## 3.2 注册（/api/auth/register）

文件：`AuthSvc.java`

调用点：

- 第261行：给邀请人记录 `邀请注册`（成功邀请用户注册）
- 第262行：给邀请人记录 `邀请码注册商户`（用于同 IP 当天限制统计）
- 第263行：给新用户记录 `注册成功`
- 第271行：异常兜底记录 `注册失败：...`（`uid=0`）

关键限制依赖日志：

- 第250行调用 `countLogByTypeAndIpSince(INVITE_REGISTER_LOG_TYPE, ip, dayStart)`
- 对应 `UserDao.java` 第224行 SQL：按 `type + ip + 时间` 计数

也就是说：注册风控已把 `qingka_wangke_log` 当作业务统计数据源。

## 3.3 重置密码（/api/auth/forget-password/reset）

文件：`AuthSvc.java`

调用点：

- 第186行：重置成功 -> `忘记密码 / 重置密码成功`
- 第192行：异常 -> `忘记密码 / 重置密码失败：...`（`uid=0`）

接口入口：`AuthCtl.java` 第61行。

## 3.4 立即下单页（/#/wkgl/ljxd）

前端页面：`src/views/wkgl/ljxd/index.vue`

- `handleQueryCourses`（约第1052行）触发查课
- `handleSubmitLjxd`（约第1092行）触发提交下单

后端接口：`backend/java/src/main/java/com/qingka/minimal/wkgl/ljxd/controller/LjxdController.java`

- `/get`、`/get_batch` -> 查课
- `/add` -> 下单

服务实现：`backend/java/src/main/java/com/qingka/minimal/wkgl/ljxd/service/impl/LjxdServiceImpl.java`

已记录日志点：

- 第293 / 820行：`查课`，内容含 商品名 + 账号信息
- 第297 / 823行：`本地查课率`
- 第433行：`添加任务`，`money` 为负数（扣费）
- 第1131行：`扣费操作`（查课率过低惩罚）

说明：`LjxdServiceImpl` 注入的是 `WangkeLogSvc`（第4、91、106行），不是旧版 `LjxdLogSvc`。

## 4. 日志展示“样式”是怎么来的（你新增 type 时要看）

操作日志页：`src/views/grzx/czrz/index.vue`

### 4.1 `type` 到标签颜色映射

- `typeTagMap` 在第94行定义
- `resolveTypeTag` 第293行
- 未命中映射时默认 `primary`

如果你新增了新动作类型（例如 `批量导入课程`），想要固定颜色，记得加到 `typeTagMap`。

### 4.2 `money` 到状态映射

`resolveMoneyStatus`（第297行）：

- `money > 0` => `增加`（success）
- `money < 0` => `扣减`（danger）
- `money == 0` => `无变动`（info）

所以你在新页面记录日志时，`money` 的符号要统一。

## 5. 在其他页面适配时的统一规范

## 5.1 后端接入位置（建议）

优先在 Service 层埋点，不放 Controller：

- Service 更接近业务成功/失败边界
- 便于事务内记录“成功动作”
- 失败路径可以统一 `catch` 记录

## 5.2 注入与常量模板

```java
@Service
public class XxxSvc {
  private static final String LOG_TYPE_XXX = "你的动作类型";
  private final WangkeLogSvc wangkeLogSvc;

  public XxxSvc(WangkeLogSvc wangkeLogSvc) {
    this.wangkeLogSvc = wangkeLogSvc;
  }
}
```

## 5.3 成功/失败双分支模板

```java
public void doSomething(Integer uid, String bizId) {
  try {
    // 1) 参数校验
    // 2) 数据库写入/调用上游

    wangkeLogSvc.recordAction(
      uid,
      "你的类型",
      "操作成功：bizId=" + bizId,
      "0"
    );
  } catch (Exception ex) {
    wangkeLogSvc.recordAction(
      uid == null ? 0 : uid,
      "你的类型",
      "操作失败：" + safeMsg(ex.getMessage()),
      "0"
    );
    throw ex;
  }
}
```

说明：

- 对“未知用户”或“登录前行为”，`uid` 传 `0`
- `safeMsg` 要截断换行和超长文本（参考 `AuthSvc.safeMsg`）

## 5.4 `type/text/money` 推荐规范

- `type`：短、稳定、可筛选（例：`登录`、`导入账号`、`批量下单`）
- `text`：一句话包含关键实体（例：`批量导入成功：共32条`）
- `money`：必须是字符串且带符号

建议：

- 加钱：`+10`
- 扣费：`-0.50`
- 无金额变化：`0`

## 5.5 文本长度控制（避免日志悄悄丢失）

`qingka_wangke_log.text` 是 `varchar(255)`（`数据库更新/数据库结构.sql` 第394行）。

建议：

- `text` 控制在 200 字以内
- 不要直接拼完整大 JSON
- 大对象改成“主键 + 摘要”

## 6. 配置与依赖检查（适配前先过一遍）

1. 数据表结构
- `qingka_wangke_log` 需包含：`smoney/city/address`（见 `数据库结构.sql` 第396/398/399行）

2. 网络与超时
- `resolveLocation` 会请求 `https://ipapi.co/{ip}/json/`
- 即使超时/失败也不会影响主业务（只影响日志地理字段）

3. 反向代理头
- IP 解析优先：`CF-Connecting-IP`、`X-Forwarded-For`、`X-Real-IP` 等
- 若网关未透传，日志 IP 可能退化为内网地址或 `0.0.0.0`

4. 请求上下文
- 若在异步线程或非 Web 场景调用 `wlog`，可能拿不到 request，IP 会回退默认值

## 7. 参考案例（可直接改造）

## 案例A：登录/注册类（无金额变化）

```java
wangkeLogSvc.recordAction(uid, "登录", "登录成功", "0");
wangkeLogSvc.recordAction(0, "注册", "注册失败：邀请码无效", "0");
```

## 案例B：下单扣费类（有金额变化）

```java
wangkeLogSvc.wlog(uid, "添加任务", "提交课程成功：课程ID=K10086", "-1.20");
```

## 案例C：批量操作类（建议记录数量）

```java
wangkeLogSvc.recordAction(uid, "批量导入账号", "导入成功，共 48 条", "0");
```

## 案例D：新增类型后前端样式同步

文件：`src/views/grzx/czrz/index.vue`

```ts
const typeTagMap: Record<string, TagType> = {
  ...,
  批量导入账号: 'warning',
  手动补单: 'danger'
}
```

## 8. 与旧写法的兼容建议

仓库里还有部分模块直接 `INSERT qingka_wangke_log(uid,type,text,money,ip,addtime)`（如 `ZxczMap/ZysqMap/DlglMap`）。

建议新页面统一改为 `WangkeLogSvc`，原因：

- 自动补 `smoney`
- 自动 IP 地理信息
- 更健壮的 IP 解析与异常兜底
- 统一日志行为，减少重复 SQL

## 9. 你在新页面落地时的最小检查清单

1. Service 注入 `WangkeLogSvc`
2. 定义稳定的 `LOG_TYPE_*` 常量
3. 成功路径记一条，失败路径记一条
4. `money` 符号正确（+/-/0）
5. `text` 不超过 200 字
6. 新 `type` 若需固定颜色，同步 `grzx/czrz` 的 `typeTagMap`
7. 在“操作日志列表”页面确认新增日志可检索、可导出

---

如果你下一步要我直接帮你把某个具体页面（例如 `grzx/*` 或 `xtgl/*`）按这套规范补上日志，我可以直接按这份文档给你改到位（包括后端埋点 + 前端类型样式映射）。
