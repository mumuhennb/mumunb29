/*
  通知中心系统模板初始化（可重复执行）
  依赖表：qingka_wangke_tzmb（uk_mb_code）
*/
SET NAMES utf8mb4;

/* 兼容旧编码迁移：sys_* => 中文缩写编码 */
UPDATE `qingka_wangke_tzmb` SET `mb_code` = 'zcyzm', `updated_at` = NOW()
WHERE `mb_code` = 'sys_register_code'
  AND NOT EXISTS (SELECT 1 FROM (SELECT `mb_code` FROM `qingka_wangke_tzmb`) t WHERE t.`mb_code` = 'zcyzm');
UPDATE `qingka_wangke_tzmb` SET `mb_code` = 'dltz', `updated_at` = NOW()
WHERE `mb_code` = 'sys_login_notice'
  AND NOT EXISTS (SELECT 1 FROM (SELECT `mb_code` FROM `qingka_wangke_tzmb`) t WHERE t.`mb_code` = 'dltz');
UPDATE `qingka_wangke_tzmb` SET `mb_code` = 'yetx', `updated_at` = NOW()
WHERE `mb_code` = 'sys_balance_alert'
  AND NOT EXISTS (SELECT 1 FROM (SELECT `mb_code` FROM `qingka_wangke_tzmb`) t WHERE t.`mb_code` = 'yetx');
UPDATE `qingka_wangke_tzmb` SET `mb_code` = 'xgmm', `updated_at` = NOW()
WHERE `mb_code` = 'sys_password_changed'
  AND NOT EXISTS (SELECT 1 FROM (SELECT `mb_code` FROM `qingka_wangke_tzmb`) t WHERE t.`mb_code` = 'xgmm');
UPDATE `qingka_wangke_tzmb` SET `mb_code` = 'czmm', `updated_at` = NOW()
WHERE `mb_code` = 'sys_password_reset'
  AND NOT EXISTS (SELECT 1 FROM (SELECT `mb_code` FROM `qingka_wangke_tzmb`) t WHERE t.`mb_code` = 'czmm');
UPDATE `qingka_wangke_tzmb` SET `mb_code` = 'bzxshb', `updated_at` = NOW()
WHERE `mb_code` = 'sys_sales_weekly'
  AND NOT EXISTS (SELECT 1 FROM (SELECT `mb_code` FROM `qingka_wangke_tzmb`) t WHERE t.`mb_code` = 'bzxshb');
UPDATE `qingka_wangke_tzmb` SET `mb_code` = 'byxshb', `updated_at` = NOW()
WHERE `mb_code` = 'sys_sales_monthly'
  AND NOT EXISTS (SELECT 1 FROM (SELECT `mb_code` FROM `qingka_wangke_tzmb`) t WHERE t.`mb_code` = 'byxshb');
UPDATE `qingka_wangke_tzmb` SET `mb_code` = 'ndxshb', `updated_at` = NOW()
WHERE `mb_code` = 'sys_sales_yearly'
  AND NOT EXISTS (SELECT 1 FROM (SELECT `mb_code` FROM `qingka_wangke_tzmb`) t WHERE t.`mb_code` = 'ndxshb');
UPDATE `qingka_wangke_tzmb` SET `mb_code` = 'ddyctz', `updated_at` = NOW()
WHERE `mb_code` = 'sys_order_exception'
  AND NOT EXISTS (SELECT 1 FROM (SELECT `mb_code` FROM `qingka_wangke_tzmb`) t WHERE t.`mb_code` = 'ddyctz');
UPDATE `qingka_wangke_tzmb` SET `mb_code` = 'ddwctz', `updated_at` = NOW()
WHERE `mb_code` = 'sys_order_completed'
  AND NOT EXISTS (SELECT 1 FROM (SELECT `mb_code` FROM `qingka_wangke_tzmb`) t WHERE t.`mb_code` = 'ddwctz');
UPDATE `qingka_wangke_tzmb` SET `mb_code` = 'hyyetz', `updated_at` = NOW()
WHERE `mb_code` = 'sys_supply_balance_alert'
  AND NOT EXISTS (SELECT 1 FROM (SELECT `mb_code` FROM `qingka_wangke_tzmb`) t WHERE t.`mb_code` = 'hyyetz');
UPDATE `qingka_wangke_tzmb` SET `mb_code` = 'yqzctz', `updated_at` = NOW()
WHERE `mb_code` = 'sys_invite_register_owner'
  AND NOT EXISTS (SELECT 1 FROM (SELECT `mb_code` FROM `qingka_wangke_tzmb`) t WHERE t.`mb_code` = 'yqzctz');
UPDATE `qingka_wangke_tzmb` SET `mb_code` = 'xgggtz', `updated_at` = NOW()
WHERE `mb_code` = 'sys_new_announcement'
  AND NOT EXISTS (SELECT 1 FROM (SELECT `mb_code` FROM `qingka_wangke_tzmb`) t WHERE t.`mb_code` = 'xgggtz');
UPDATE `qingka_wangke_tzmb` SET `mb_code` = 'gdtx', `updated_at` = NOW()
WHERE `mb_code` = 'sys_ticket_reminder'
  AND NOT EXISTS (SELECT 1 FROM (SELECT `mb_code` FROM `qingka_wangke_tzmb`) t WHERE t.`mb_code` = 'gdtx');
UPDATE `qingka_wangke_tzmb` SET `mb_code` = 'gdyxfh', `updated_at` = NOW()
WHERE `mb_code` = 'sys_ticket_reply'
  AND NOT EXISTS (SELECT 1 FROM (SELECT `mb_code` FROM `qingka_wangke_tzmb`) t WHERE t.`mb_code` = 'gdyxfh');

INSERT INTO `qingka_wangke_tzmb` (
  `mb_code`,
  `mb_name`,
  `event_key`,
  `title_tpl`,
  `content_tpl`,
  `channel_default`,
  `variables_demo`,
  `enabled`,
  `is_system`,
  `sort`,
  `remark`,
  `created_uid`,
  `updated_uid`,
  `created_at`,
  `updated_at`
) VALUES
(
  'zcyzm',
  '注册验证码',
  'register_code',
  '【系统通知】注册验证码：{{code}}',
  '<div style="font-family:Arial,sans-serif;line-height:1.8;"><h3 style="margin:0 0 10px;">注册验证码</h3><p>您好，{{name}}（{{user}}）</p><p>您的验证码为：<b style="color:#1677ff;">{{code}}</b></p><p>有效期 {{expire_min}} 分钟，请勿泄露。</p></div>',
  'showdoc,email,tg',
  '{"uid":"10001","user":"test_user","name":"测试用户","code":"654321","expire_min":"5"}',
  1,
  1,
  10,
  '系统内置模板',
  1,
  1,
  NOW(),
  NOW()
),
(
  'dltz',
  '登录通知',
  'login_notice',
  '【系统通知】账号登录提醒',
  '<div style="font-family:Arial,sans-serif;line-height:1.8;"><h3 style="margin:0 0 10px;">登录提醒</h3><p>账号：{{user}}</p><p>登录IP：{{ip}}</p><p>登录设备：{{device}}</p><p>登录时间：{{time}}</p></div>',
  'showdoc,email,tg',
  '{"uid":"10001","user":"test_user","ip":"127.0.0.1","device":"Chrome / Windows","time":"2026-03-07 10:00:00"}',
  1,
  1,
  20,
  '系统内置模板',
  1,
  1,
  NOW(),
  NOW()
),
(
  'yetx',
  '余额提醒',
  'balance_alert',
  '【系统通知】余额提醒：当前余额 {{balance}} 元',
  '<div style="font-family:Arial,sans-serif;line-height:1.8;"><h3 style="margin:0 0 10px;">余额提醒</h3><p>账号：{{user}}</p><p>当前余额：<b style="color:#fa8c16;">{{balance}}</b> 元</p><p>阈值：{{threshold}} 元</p><p>请及时充值，避免影响业务。</p></div>',
  'showdoc,email,tg',
  '{"uid":"10001","user":"test_user","balance":"18.50","threshold":"20.00"}',
  1,
  1,
  30,
  '系统内置模板',
  1,
  1,
  NOW(),
  NOW()
),
(
  'xgmm',
  '修改密码通知',
  'password_changed',
  '【系统通知】密码已修改',
  '<div style="font-family:Arial,sans-serif;line-height:1.8;"><h3 style="margin:0 0 10px;">密码修改成功</h3><p>账号：{{user}}</p><p>修改时间：{{time}}</p><p>操作IP：{{ip}}</p><p>如非本人操作，请立即重置密码并联系管理员。</p></div>',
  'showdoc,email,tg',
  '{"uid":"10001","user":"test_user","time":"2026-03-07 10:00:00","ip":"127.0.0.1"}',
  1,
  1,
  40,
  '系统内置模板',
  1,
  1,
  NOW(),
  NOW()
),
(
  'czmm',
  '重置密码通知',
  'password_reset',
  '【系统通知】密码重置验证码：{{code}}',
  '<div style="font-family:Arial,sans-serif;line-height:1.8;"><h3 style="margin:0 0 10px;">重置密码</h3><p>账号：{{user}}</p><p>验证码：<b style="color:#1677ff;">{{code}}</b></p><p>有效期 {{expire_min}} 分钟。</p></div>',
  'showdoc,email,tg',
  '{"uid":"10001","user":"test_user","code":"889900","expire_min":"10"}',
  1,
  1,
  50,
  '系统内置模板',
  1,
  1,
  NOW(),
  NOW()
),
(
  'bzxshb',
  '本周销售汇报',
  'sales_weekly',
  '【销售汇报】本周销售：{{week_range}}',
  '<div style="font-family:Arial,sans-serif;line-height:1.8;"><h3 style="margin:0 0 10px;">本周销售汇报</h3><p>统计周期：{{week_range}}</p><p>订单数：{{order_count}}</p><p>销售额：{{sales_amount}} 元</p><p>毛利：{{profit_amount}} 元</p></div>',
  'showdoc,email,tg',
  '{"week_range":"2026-03-01 ~ 2026-03-07","order_count":"268","sales_amount":"86521.00","profit_amount":"13220.00"}',
  1,
  1,
  60,
  '系统内置模板',
  1,
  1,
  NOW(),
  NOW()
),
(
  'byxshb',
  '本月销售汇报',
  'sales_monthly',
  '【销售汇报】本月销售：{{month}}',
  '<div style="font-family:Arial,sans-serif;line-height:1.8;"><h3 style="margin:0 0 10px;">本月销售汇报</h3><p>统计月份：{{month}}</p><p>订单数：{{order_count}}</p><p>销售额：{{sales_amount}} 元</p><p>同比：{{yoy_rate}}</p></div>',
  'showdoc,email,tg',
  '{"month":"2026-03","order_count":"1132","sales_amount":"328000.00","yoy_rate":"+12.3%"}',
  1,
  1,
  70,
  '系统内置模板',
  1,
  1,
  NOW(),
  NOW()
),
(
  'ndxshb',
  '年度销售汇报',
  'sales_yearly',
  '【销售汇报】年度汇总：{{year}}',
  '<div style="font-family:Arial,sans-serif;line-height:1.8;"><h3 style="margin:0 0 10px;">年度销售汇报</h3><p>统计年度：{{year}}</p><p>订单数：{{order_count}}</p><p>销售额：{{sales_amount}} 元</p><p>目标达成率：{{target_rate}}</p></div>',
  'showdoc,email,tg',
  '{"year":"2026","order_count":"12560","sales_amount":"3980000.00","target_rate":"102.8%"}',
  1,
  1,
  80,
  '系统内置模板',
  1,
  1,
  NOW(),
  NOW()
),
(
  'ddyctz',
  '订单异常通知',
  'order_exception',
  '【订单异常】订单 {{order_no}}',
  '<div style="font-family:Arial,sans-serif;line-height:1.8;"><h3 style="margin:0 0 10px;">订单异常通知</h3><p>订单号：{{order_no}}</p><p>异常类型：{{exception_type}}</p><p>异常描述：{{exception_msg}}</p><p>发生时间：{{time}}</p></div>',
  'showdoc,email,tg',
  '{"order_no":"DD202603070001","exception_type":"超时","exception_msg":"回调超时超过30分钟","time":"2026-03-07 10:00:00"}',
  1,
  1,
  90,
  '系统内置模板',
  1,
  1,
  NOW(),
  NOW()
),
(
  'ddwctz',
  '订单完成通知',
  'order_completed',
  '【订单完成】订单 {{order_no}} 已完成',
  '<div style="font-family:Arial,sans-serif;line-height:1.8;"><h3 style="margin:0 0 10px;">订单完成通知</h3><p>订单号：{{order_no}}</p><p>用户：{{user}}</p><p>金额：{{amount}} 元</p><p>完成时间：{{time}}</p></div>',
  'showdoc,email,tg',
  '{"order_no":"DD202603070002","user":"test_user","amount":"128.00","time":"2026-03-07 10:00:00"}',
  1,
  1,
  100,
  '系统内置模板',
  1,
  1,
  NOW(),
  NOW()
),
(
  'hyyetz',
  '货源余额通知',
  'supply_balance_alert',
  '【货源余额】{{supply_name}} 余额不足',
  '<div style="font-family:Arial,sans-serif;line-height:1.8;"><h3 style="margin:0 0 10px;">货源余额通知</h3><p>货源：{{supply_name}}</p><p>当前余额：{{balance}}</p><p>告警阈值：{{threshold}}</p><p>请及时补充余额。</p></div>',
  'showdoc,email,tg',
  '{"supply_name":"主站货源A","balance":"9.50","threshold":"20.00"}',
  1,
  1,
  110,
  '系统内置模板',
  1,
  1,
  NOW(),
  NOW()
),
(
  'yqzctz',
  '邀请注册通知（邀请码所属人）',
  'invite_register_owner',
  '【邀请注册】你的邀请码有新用户注册',
  '<div style="font-family:Arial,sans-serif;line-height:1.8;"><h3 style="margin:0 0 10px;">邀请注册通知</h3><p>邀请码：{{invite_code}}</p><p>新用户：{{new_user}}</p><p>注册时间：{{time}}</p></div>',
  'showdoc,email,tg',
  '{"invite_code":"ABCDEF","new_user":"new_user_01","time":"2026-03-07 10:00:00"}',
  1,
  1,
  120,
  '系统内置模板',
  1,
  1,
  NOW(),
  NOW()
),
(
  'xgggtz',
  '新公告通知',
  'new_announcement',
  '【新公告】{{announcement_title}}',
  '<div style="font-family:Arial,sans-serif;line-height:1.8;"><h3 style="margin:0 0 10px;">新公告通知</h3><p>标题：{{announcement_title}}</p><p>发布时间：{{time}}</p><p>摘要：{{summary}}</p></div>',
  'showdoc,email,tg',
  '{"announcement_title":"系统维护通知","time":"2026-03-07 10:00:00","summary":"今晚23:00进行系统升级"}',
  1,
  1,
  130,
  '系统内置模板',
  1,
  1,
  NOW(),
  NOW()
),
(
  'gdtx',
  '工单提醒',
  'ticket_reminder',
  '【工单提醒】工单 {{ticket_no}} 待处理',
  '<div style="font-family:Arial,sans-serif;line-height:1.8;"><h3 style="margin:0 0 10px;">工单提醒</h3><p>工单号：{{ticket_no}}</p><p>标题：{{ticket_title}}</p><p>优先级：{{priority}}</p><p>请尽快处理。</p></div>',
  'showdoc,email,tg',
  '{"ticket_no":"GD20260307001","ticket_title":"接口超时","priority":"高"}',
  1,
  1,
  140,
  '系统内置模板',
  1,
  1,
  NOW(),
  NOW()
),
(
  'gdyxfh',
  '工单有新回复',
  'ticket_reply',
  '【工单回复】工单 {{ticket_no}} 有新回复',
  '<div style="font-family:Arial,sans-serif;line-height:1.8;"><h3 style="margin:0 0 10px;">工单新回复通知</h3><p>工单号：{{ticket_no}}</p><p>回复人：{{reply_user}}</p><p>回复内容：{{reply_text}}</p><p>时间：{{time}}</p></div>',
  'showdoc,email,tg',
  '{"ticket_no":"GD20260307001","reply_user":"客服A","reply_text":"问题已定位，正在修复","time":"2026-03-07 10:00:00"}',
  1,
  1,
  150,
  '系统内置模板',
  1,
  1,
  NOW(),
  NOW()
)
ON DUPLICATE KEY UPDATE
  `mb_name` = VALUES(`mb_name`),
  `event_key` = VALUES(`event_key`),
  `title_tpl` = VALUES(`title_tpl`),
  `content_tpl` = VALUES(`content_tpl`),
  `channel_default` = VALUES(`channel_default`),
  `variables_demo` = VALUES(`variables_demo`),
  `enabled` = VALUES(`enabled`),
  `is_system` = VALUES(`is_system`),
  `sort` = VALUES(`sort`),
  `remark` = VALUES(`remark`),
  `updated_uid` = VALUES(`updated_uid`),
  `updated_at` = NOW();
