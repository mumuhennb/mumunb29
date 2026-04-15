---
id: OPS-LWXD-YYLW-8TAB-SMOKE-20260404
title: LWXD/YYLW 8-Tab Smoke Checklist (2026-04-04)
layer: L4_operations
module: lwxd-yylw
status: active
owner: engineering
updated_at: 2026-04-04
tags: [lwxd, yylw, smoke, checklist]
---

# Preconditions
1. `#/xtgl/sppz/hypz` has an active yylw source row:
- `pt in (yylw,youyou)`
- `biz_category=lunwen`
- `status=0`

2. SQL initialized:
- `sql/lwxd-yylw-hypz-source-align-20260404.sql`
- `sql/lwxd-yylw-service-config-php-parity-20260404.sql`

# Tab Smoke Steps
1. Paper Writing
- fill title/major/word_count
- click `Generate Titles` -> suggestions returned
- click `Generate Outline` -> outline returned
- click `Submit Current Task` -> task appears in list

2. Dedup
- choose `rewrite` text mode and submit
- choose `polish` document mode and submit with doc/docx
- tools sub-tab: run word-count parse + proposal parse

3. Formatting
- load templates dropdown
- upload doc/docx and submit

4. Taskbook
- title mode submit
- file mode submit

5. Proposal
- title mode submit
- file mode submit

6. Literature Review
- keyword search returns payload
- submit creates review task

7. PPT
- upload + template + submit
- outline update and generate both return success

8. Manager
- paper list query
- addon generate/status for taskbook/proposal
- management download URL returned
- history query and template CRUD available

# Expected Result
- All 8 tabs are clickable and executable.
- No runtime error from yylw tab injection/store.
- Upstream unavailable case still falls back with readable response and local data.