---
id: MOD-LWXD-YYLW-PHP-ALIGN-20260404
title: LWXD/YYLW PHP 1:1 Alignment Notes
layer: L3_modules
module: lwxd-yylw
status: active
owner: engineering
updated_at: 2026-04-04
tags: [lwxd, yylw, php-migration, compatibility]
---

# Scope
Align `/lwxd/yylw` with old PHP page behavior for 4 zones:
- parse tools
- history query
- paper management
- template management

# Input/Output Compatibility
- request aliases:
  - `task_id` + `taskId`
  - `file_type` + `fileType`
  - `template_id` + `templateId`
- response aliases:
  - list returns both `items` and `list`
  - addon returns both `addon_type` and `addonType`
  - task identity returns both `task_id` and `taskId`

# Behavior Alignment
1. Parse tools
- parse word count returns both `word_count` and `wordCount`
- proposal parse preserves legacy-friendly keys and messages

2. History query
- first call legacy actions (`*_history`)
- fallback to direct API path
- fallback to local history if upstream unavailable

3. Paper management
- list: prefer `paper_history`
- addon generate/status aligned to legacy actions:
  - `generate_paper_taskbook`
  - `generate_paper_proposal`
  - `get_paper_taskbook_status`
  - `get_paper_proposal_status`
- download supports legacy `download_paper_management` URL shape and direct URL fallback

4. Template management
- supports legacy semantics for list/detail/create/update/delete
- upload cover / parse format accept both `templateId` and `template_id`
