# KB 地图

## 层级索引

- `L0_raw`：原始证据
- `L1_rules`：规范基线
  - [安全基线](../L1_rules/security-baseline.md)
  - [SQL 脚本命名规范（中文+阿拉伯序号）](../L1_rules/SQL脚本命名规则.md)
  - [分层知识库文件命名与更新规则](../L1_rules/知识库文件命名与更新规则.md)
- `L2_architecture`：架构链路
  - [鉴权与安装链路](../L2_architecture/auth-install-flow.md)
  - [论文下单（优优）复刻架构草案](../L2_architecture/lwxd-yylw-architecture.md)
  - [论文下单-优优论文 MVP 骨架架构（2026-04-03）](../L2_architecture/lwxd-yylw-mvp-skeleton-20260403.md)
- `L3_modules`：模块知识
  - [Auth 模块总览](../L3_modules/auth/README.md)
  - [Install 模块总览](../L3_modules/install/install-flow.md)
  - [ZXCZ 模块总览](../L3_modules/zxcz/README.md)
  - [在线商城游客鉴权升级（2026-04-11）](../L3_modules/zxcz/在线商城游客鉴权升级_20260411.md)
  - [在线商城令牌配置可视化（2026-04-11）](../L3_modules/zxcz/在线商城令牌配置可视化_20260411.md)
  - [论文下单模块总览（LWXD）](../L3_modules/lwxd/论文下单模块总览.md)
  - [LWXD/YYLW 模块骨架说明（2026-04-03）](../L3_modules/lwxd/yylw-mvp-skeleton.md)
  - [LWXD/YYLW 论文写作 Tab PHP 复刻落地（2026-04-04）](../L3_modules/lwxd/yylw-paper-tab-php-rebuild-20260404.md)
  - [LWXD/YYLW 剩余 7 个 Tab PHP 1:1 对齐落地（2026-04-04）](../L3_modules/lwxd/yylw-tabs-parity-batch2-20260404.md)
- `L4_operations`：运维手册
  - [部署运行手册](../L4_operations/deploy-runbook.md)
  - [上线安全检查清单](../L4_operations/security-checklist.md)
  - [三迭代修复路线图](../L4_operations/remediation-iterations-plan.md)
  - [P0 任务拆分（按文件/模块）](../L4_operations/p0-task-breakdown.md)
  - [P1 任务拆分与落地记录](../L4_operations/p1-task-breakdown.md)
  - [P2 任务拆分与落地记录](../L4_operations/p2-task-breakdown.md)
  - [ZXCZ P0/P1/P2 落地记录（2026-04-02）](../L4_operations/zxcz-iterations-p0-p2-20260402.md)
  - [在线商城游客令牌鉴权升级（2026-04-11）](../L4_operations/在线商城游客令牌鉴权升级_20260411.md)
  - [在线商城令牌配置可视化发布记录（2026-04-11）](../L4_operations/在线商城令牌配置可视化发布记录_20260411.md)
  - [表格分页位置全局排查与统一修复（2026-04-03）](../L4_operations/table-pagination-layout-unification-20260403.md)
  - [默认每页 10 条统一修复（2026-04-03）](../L4_operations/pagination-default-size-10-unification-20260403.md)
  - [优优论文复刻计划（单页化实施，2026-04-03）](../L4_operations/lwxd-yylw-replication-plan-20260403.md)
  - [LWXD/YYLW 本地执行 SQL 手册（2026-04-03）](../L4_operations/lwxd-yylw-sql-runbook-20260403.md)
  - [LWXD/YYLW 单页前端联调版落地记录（2026-04-04）](../L4_operations/lwxd-yylw-single-page-frontend-20260404.md)
  - [LWXD/YYLW 七个 Tab 联调冒烟手册（2026-04-04）](../L4_operations/lwxd-yylw-tabs-smoke-runbook-20260404.md)
  - [论文大类新增智文论文（zwlw）服务配置接入（2026-04-05）](../L4_operations/lwxd-zwlw-hypz-service-config-20260405.md)
  - [论文下单与强国下单菜单调整（2026-04-06）](../L4_operations/论文下单与强国下单菜单调整_20260406.md)
  - [爱点助手接入联调记录（2026-04-06，含开题/任务书/AIGC全流程）](../L4_operations/爱点助手接入联调记录_20260406.md)
  - [爱点论文 PHP 单页全量复刻（2026-04-06）](../L4_operations/爱点论文PHP单页全量复刻_20260406.md)
  - [LWXD/ADZS 写作中心 seniorpaper 首批复刻（2026-04-06）](../L4_operations/lwxd-adzs-write-center-seniorpaper-parity-20260406.md)
  - [LWXD/ADZS 非写作中心 Tab 对齐（2026-04-06）](../L4_operations/lwxd-adzs-tabs-parity-non-write-center-20260406.md)
  - [货源 goods_pz 通用配置升级（2026-04-06）](../L4_operations/货源goods_pz通用配置升级_20260406.md)
  - [论文价格统一迁移到 goods_pz（2026-04-06）](../L4_operations/论文价格统一迁移到goods_pz_20260406.md)
  - [论文价格 goods_pz 空配置修复（2026-04-06）](../L4_operations/论文价格goods_pz空配置修复_20260406.md)
- `L5_security`：安全台账
  - [漏洞总台账](../L5_security/vuln-register.md)
  - [KB-SEC-0001 验证码明文返回](../L5_security/KB-SEC-0001-captcha.md)
  - [KB-SEC-0002 密码明文/MD5](../L5_security/KB-SEC-0002-password-storage.md)
  - [KB-SEC-0003 XSS 风险面](../L5_security/KB-SEC-0003-xss-surfaces.md)
  - [KB-SEC-0004 安装流程鉴权死锁](../L5_security/KB-SEC-0004-install-guard.md)
  - [KB-SEC-0005 Token 生命周期缺失](../L5_security/KB-SEC-0005-token-lifecycle.md)
  - [KB-SEC-0006 xlsx 风险豁免](../L5_security/KB-SEC-0006-dependency-waiver-xlsx.md)
  - [KB-SEC-0007 CI 安全闸门缺失](../L5_security/KB-SEC-0007-ci-security-gate.md)
- `L6_decisions`：架构决策
  - [ADR-0001 分层知识库策略](../L6_decisions/ADR-0001-kb-layering.md)
  - [ADR-0002 优优论文复刻采用单页前端与供应商适配层](../L6_decisions/ADR-0002-yylw-single-page-and-adapter.md)

## 当前优先任务

见 [任务看板](./backlog.md)
