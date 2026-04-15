---
id: ARCH-LWXD-YYLW-UPSTREAM-20260404
title: LWXD/YYLW Upstream Source Selection (hypz)
layer: L2_architecture
module: lwxd-yylw
status: active
owner: engineering
updated_at: 2026-04-04
tags: [lwxd, yylw, hypz, upstream]
---

# Goal
Keep `/lwxd/yylw` source selection consistent with old PHP behavior and current hypz page semantics:
- table: `qingka_wangke_huoyuan`
- category: `biz_category = lunwen` (paper category)
- type: `pt in (yylw, youyou)`
- enabled: `status = 0`

# Selection Rule
1. If `biz_category` column exists:
- only accept rows matching `biz_category=lunwen` + `pt in (yylw,youyou)`
- if `status` exists, require `status=0`
- choose latest by `hid desc` (fallback `id desc`)
- if no strict row exists, treat upstream as not configured

2. If `biz_category` column does not exist (legacy DB):
- fallback to `pt in (yylw,youyou)`
- if `status` exists, require `status=0`
- choose latest by `hid/id desc`

# Credential Mapping
- base URL: `url / api_url / base_url / host`
- token: `token / api_token / auth_token`
- username: `user / username / account / login_username`
- password: `password / pass / pwd / login_password`

# Observability
`GET /api/lwxd/yylw/health` exposes:
- `upstreamConfigured`
- `upstreamBaseUrl`
- `upstreamSource` (`id,name,pt,biz_category,status,url`)
