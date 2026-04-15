---
id: OPS-LWXD-YYLW-HYPZ-RUNBOOK-20260404
title: LWXD/YYLW hypz Sync Runbook
author: engineering
layer: L4_operations
module: lwxd-yylw
status: active
updated_at: 2026-04-04
tags: [ops, lwxd, yylw, hypz, sql]
---

# Purpose
Ensure `/lwxd/yylw` always reads upstream from hypz paper-category yylw rows.

# Execute
Run SQL:
1. `sql/lwxd-yylw-hypz-source-align-20260404.sql`
2. `sql/lwxd-yylw-paper-tab-parity-20260404.sql`

# Verify
1. Hypz page (`#/xtgl/sppz/hypz`)
- filter category = paper (`biz_category=lunwen`)
- confirm type = yylw/youyou (`pt=yylw` or `youyou`)
- confirm active row has `status=0`

2. Yylw page (`#/lwxd/yylw`)
- open health status
- confirm:
  - `upstreamConfigured=true`
  - `upstreamSource.pt` is `yylw` or `youyou`
  - `upstreamSource.biz_category=lunwen`
  - `upstreamSource.status=0`

3. Smoke test 4 zones
- parse tools: parse word count + parse proposal
- history query: paper/rewrite/taskbook/proposal
- paper management: list + generate + status + download
- template management: list/detail/create/update/delete/cover/parse

# Notes
- If no strict row exists in `lunwen+yylw/youyou`, yylw treats upstream as not configured.
- API aliases are compatibility-safe for mixed camel/snake traffic.
