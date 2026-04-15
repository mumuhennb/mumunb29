# 安全修复看板
> 最后更新：2026-04-02
> 三迭代总计划：`../L4_operations/remediation-iterations-plan.md`
> P0 任务拆分：`../L4_operations/p0-task-breakdown.md`
> P1 任务拆分：`../L4_operations/p1-task-breakdown.md`

## 迭代 1：上线阻断项（P0）
| 状态 | 任务ID | 目标 | 当前结果 |
|---|---|---|---|
| `review` | `P0-01` (`SEC-101`) | 密码仅存哈希，兼容旧密码并登录后自动升级 | 已落地，待灰度回归 |
| `review` | `P0-02` (`SEC-102`) | 验证码后端不返回答案，支持一次性/过期失效 | 已落地，待联调复核 |
| `review` | `P0-03` (`SEC-103`) | 登录/验证码/忘记密码接口限流（IP+账号） | 已落地，待压测验证 |
| `review` | `P0-04` (`SEC-104`) | 修复高风险 XSS 渲染面 | 已落地，待业务页面全量回归 |
| `review` | `P0-05` (`SEC-105`) | 安装流程打通并增加仅未安装可用保护 | 已落地，待部署脚本联调 |
| `review` | `P0-06` (`SEC-106`) | 未授权统一 401/403 语义 | 已落地，网关待联调确认 |

## 迭代 2：安全加固（P1）
| 状态 | 任务ID | 目标 | 当前结果 |
|---|---|---|---|
| `review` | `P1-01` (`SEC-201`) | 短期 access、refresh 轮换、服务端失效 | 已落地（含 `/api/auth/refresh` 与前端 401 自动刷新单飞） |
| `review` | `P1-02` (`SEC-202`) | 治理高危依赖（xlsx/lodash/vite链路优先） | 可修复高危已处理；仅剩 `xlsx` 2项 high（无官方补丁，已登记豁免） |
| `review` | `P1-03` (`SEC-203`) | 安全响应头与上传校验 | 已落地（CSP/nosniff/referrer-policy + 上传类型大小签名校验） |

## 迭代 3：质量与乱码治理（P2）
| 状态 | 任务ID | 目标 | 当前结果 |
|---|---|---|---|
| `review` | `P2-01` (`I18N-301`) | 中文乱码专项治理 | 已修复核心页面与后端关键错误提示乱码，新增编码巡检脚本 |
| `review` | `P2-02` (`I18N-302`) | 文案与 i18n 整理 | 已迁移 auth 关键硬编码文案到语言包，新增中英文键一致性检查 |
| `review` | `P2-03` (`DEVOPS-401`) | CI 安全闸门（SAST/SCA/DAST/编码检查） | 已新增 GitHub Actions 闸门（Semgrep + audit gate + DAST smoke + 编码检查） |

## 在线充值专项（ZXCZ）
| 状态 | 任务ID | 目标 | 当前结果 |
|---|---|---|---|
| `review` | `ZXCZ-P0` | 管理员识别一致 + 过期订单落库 + 活动参与订单标记 | 已落地（角色识别统一到 `R_SUPER/R_ADMIN/SUPER/ADMIN`、`status=3` 落库、`activity_hit` 统计） |
| `review` | `ZXCZ-P1` | 记录时间筛选 + CSV 导出 + 补单审计字段 | 已落地（`startAt/endAt`、导出接口、`repair_*` 审计） |
| `review` | `ZXCZ-P2` | 活动策略配置化（固定/随机/封顶） | 已落地（`epay_zs_hd_mode/fixed_percent/bonus_cap`） |

## 状态说明
- `todo`
- `in_progress`
- `blocked`
- `review`
- `done`
