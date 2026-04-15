---
id: OPS-LWXD-ZWLW-HYPZ-SERVICE-CONFIG-20260405
title: 论文大类新增智文论文（zwlw）服务配置接入
layer: L4_operations
module: lwxd-zwlw
status: active
owner: engineering
updated_at: 2026-04-05
tags: [ops, lwxd, zwlw, hypz, sql]
refs:
  - ../L1_rules/SQL脚本命名规则.md
---

# 目标

在 `/#/xtgl/sppz/hypz` 的论文大类中新增 `zwlw`（智文论文）接口类型，支持独立服务配置管理与默认初始化。

# 本次改动

1. 前端 `hypz` 页面支持论文服务配置按类型切换：
- `yylw` 使用原有服务配置接口
- `zwlw` 使用新服务配置接口

2. 后端 `HypzSvcImpl` 补齐 `zwlw` 服务配置接口能力：
- `GET /api/xtgl/sppz/hypz/zwlw/services`
- `POST /api/xtgl/sppz/hypz/zwlw/services`
- `DELETE /api/xtgl/sppz/hypz/zwlw/services/{serviceKey}`
- `POST /api/xtgl/sppz/hypz/zwlw/services/init`

3. `zwlw` 服务配置改为复用官方 `qingka_wangke_lunwen` 表存储，不再新增 `zwlw_price_config` 独立价格表。
4. 缺表时提示执行官方 SQL：
- `D:/QQ体验版/接受文件/29对接智文0712/29对接智文0712/qingka_wangke_lunwen.sql`

# 默认服务项

- `zhiwen6000`：论文6000字，20.00
- `zhiwen8000`：论文8000字，26.00
- `zhiwen10000`：论文10000字，32.00
- `zhiwen12000`：论文12000字，38.00
- `zhiwen15000`：论文15000字，46.00
- `zhiwenktbg`：论文增值服务-开题报告，2.00
- `zhiwenrws`：论文增值服务-任务书，2.00
- `zhiwenjiangchong`：论文增值服务-降低AIGC痕迹，5.00

# SQL

- `sql/00_SQL脚本命名规则.sql`
- 官方：`D:/QQ体验版/接受文件/29对接智文0712/29对接智文0712/qingka_wangke_lunwen.sql`
