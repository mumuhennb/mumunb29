---
id: OPS-SEC-CHECKLIST-001
title: 上线安全检查清单
layer: L4_operations
module: security
status: approved
owner: ops
updated_at: 2026-04-02
tags: [ops, security, checklist]
refs: []
---

# 上线安全检查清单

- [ ] 登录验证码接口不返回答案明文
- [ ] 密码库中无新写入明文/MD5
- [ ] 高风险 `v-html` 已替换或净化
- [ ] 未授权响应使用 HTTP 401/403
- [ ] 安装执行接口在已安装环境不可调用
- [ ] 生产依赖 high/critical 漏洞已处理或有豁免记录
- [ ] 安全日志可追溯（登录失败、限流命中、安装执行）
