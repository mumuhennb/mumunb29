# 分层知识库（KB）

本目录用于沉淀项目的可复用知识，遵循“事实 -> 规范 -> 架构 -> 模块 -> 运维 -> 安全 -> 决策”的分层方式。

## 分层说明

- `L0_raw`：原始证据（日志、扫描结果、抓包、报错）
- `L1_rules`：规范与基线（安全、编码、发布）
- `L2_architecture`：系统边界、链路、时序、数据流
- `L3_modules`：模块知识（auth/install/...）
- `L4_operations`：部署、巡检、回滚、应急
- `L5_security`：漏洞台账、修复方案、复盘
- `L6_decisions`：ADR 与关键取舍记录
- `indexes`：知识地图、任务看板、标签索引
- `templates`：文档模板

## 快速开始

1. 先读 `indexes/kb-map.md`，找到对应层和模块。
2. 新增文档时使用 `templates/` 中模板。
3. 每篇文档必须带 front matter 元数据（`id/title/layer/module/status/owner/updated_at/tags`）。
4. 变更后执行索引重建脚本，刷新 `indexes/repo-file-index.txt` 与 `indexes/git-commit-index.txt`：

```powershell
powershell -ExecutionPolicy Bypass -File docs/kb/scripts/rebuild-indexes.ps1
```

## 命名与更新规则

1. SQL 文件命名遵循：`L1_rules/SQL脚本命名规则.md`
2. 分层知识库文件命名与更新遵循：`L1_rules/知识库文件命名与更新规则.md`
3. 菜单/路由类变更必须同步更新 `L3_modules` 与 `L4_operations` 对应文档，并更新 `indexes/kb-map.md`

## 状态约定

- `draft`：草稿
- `review`：评审中
- `approved`：已确认可作为标准参考
- `deprecated`：过期，仅历史参考
