---
id: MOD-LWXD-YYLW-8TAB-PARITY-20260404
title: LWXD/YYLW 8-Tab Refactor and PHP Parity (2026-04-04)
layer: L3_modules
module: lwxd-yylw
status: active
owner: engineering
updated_at: 2026-04-04
tags: [lwxd, yylw, php-parity, frontend, compatibility]
---

# Scope
This change finalizes the split of `/lwxd/yylw` into 8 independent tab modules and reconnects the full parent-page workflow.

Tabs:
- `paper` Paper Writing
- `dedup` Intelligent Dedup (rewrite/polish/tools)
- `format` Document Formatting
- `taskbook` Taskbook
- `proposal` Proposal
- `literature` Literature Review
- `ppt` Defense PPT
- `manager` Paper Management (history + template ops)

# Frontend Architecture
- Parent page `src/views/lwxd/yylw/index.vue` now provides a unified store via `provide/inject`.
- Child tabs are split into:
  - `src/views/lwxd/yylw/tabs/TabPaper.vue`
  - `src/views/lwxd/yylw/tabs/TabDedup.vue`
  - `src/views/lwxd/yylw/tabs/TabFormat.vue`
  - `src/views/lwxd/yylw/tabs/TabTaskbook.vue`
  - `src/views/lwxd/yylw/tabs/TabProposal.vue`
  - `src/views/lwxd/yylw/tabs/TabLiterature.vue`
  - `src/views/lwxd/yylw/tabs/TabPpt.vue`
  - `src/views/lwxd/yylw/tabs/TabManager.vue`

# Behavior Alignment
1. Dedup submit path
- top tab is `dedup`, internally branches by `dedupMode`:
  - `rewrite` => `rewrite_text` / `rewrite_document`
  - `polish` => `polish_text` / `polish_document`
- tools sub-tab is non-submit, aligned with old helper behavior.

2. Proposal parse backfill
- proposal parsing backfills title/major/author/word_count into writing forms.

3. Manager flow
- manager tab keeps legacy-compatible operations:
  - paper list/addon/status/download
  - history query
  - template list/detail/create/update/delete/cover/format-parse

4. API payload compatibility
- format/ppt template list now normalizes `items/list/data` wrappers.

# Backend Compatibility Additions
- `paperManagementList` now tries legacy `get_paper_list` first, then falls back to `paper_history` and direct API.
- `listFormatTemplates` now tries legacy `get_format_templates` first.
- `listPptTemplates` now tries legacy `ppt_templates` first.
- Direct action mapping added in gateway:
  - `get_format_templates`
  - `get_paper_list`

# Validation
- Frontend lint passed for yylw page and tabs.
- Backend `mvn -q -DskipTests compile` passed.

# Hotfix Notes (2026-04-04)
1. Outline timeout stabilization
- `generateYylwOutline` request timeout is extended to 90s on frontend API call.
- Gateway read timeout increased to 90s to reduce long-running outline request failures.

2. Download robustness
- Download now tries status-first URL extraction (`download_url/result_url/url`).
- If upstream returns `filepath`, service builds direct paper download URL with `filepath` query.
- Falls back to generic task-type download URL builder only when status-first path is unavailable.
