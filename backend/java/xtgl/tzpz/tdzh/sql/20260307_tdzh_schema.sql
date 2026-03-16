/*
  通知中心基础结构（MySQL 5.7）
  说明：
  1. 为 qingka_wangke_user 补充 TG 两列（若不存在则新增）
  2. 新建 4 张通知中心表：
     - qingka_wangke_tzzh  通知账号池（平台邮箱池）
     - qingka_wangke_tzmb  通知模板
     - qingka_wangke_tzrw  通知任务
     - qingka_wangke_tzlog 通知日志
*/

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

/* =========================================================
   一、补充用户表 TG 字段（兼容 MySQL 5.7：用信息架构判断）
   ========================================================= */

/* 用户 TG Bot Token */
SET @tg_bot_token_exists := (
  SELECT COUNT(1)
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'qingka_wangke_user'
    AND COLUMN_NAME = 'tg_bot_token'
);
SET @tg_bot_token_sql := IF(
  @tg_bot_token_exists = 0,
  'ALTER TABLE `qingka_wangke_user`
     ADD COLUMN `tg_bot_token` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT ''TG机器人Token（用户自填）'' AFTER `wxshowdoc`',
  'SELECT ''skip add qingka_wangke_user.tg_bot_token'' AS msg'
);
PREPARE stmt FROM @tg_bot_token_sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

/* 用户 TG Chat ID */
SET @tg_chat_id_exists := (
  SELECT COUNT(1)
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'qingka_wangke_user'
    AND COLUMN_NAME = 'tg_chat_id'
);
SET @tg_chat_id_sql := IF(
  @tg_chat_id_exists = 0,
  'ALTER TABLE `qingka_wangke_user`
     ADD COLUMN `tg_chat_id` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT ''TG聊天ID（用户自填）'' AFTER `tg_bot_token`',
  'SELECT ''skip add qingka_wangke_user.tg_chat_id'' AS msg'
);
PREPARE stmt FROM @tg_chat_id_sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

/* =========================================================
   二、通知账号池（平台邮箱池）
   ========================================================= */

CREATE TABLE IF NOT EXISTS `qingka_wangke_tzzh` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '账号池ID',
  `channel_type` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'email' COMMENT '通道类型：当前仅 email',
  `account_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT '账号名称（管理端显示名）',
  `smtp_host` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT 'SMTP服务器地址',
  `smtp_port` int(11) NOT NULL DEFAULT 465 COMMENT 'SMTP端口',
  `smtp_secure` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'ssl' COMMENT 'SMTP加密方式：ssl/tls/none',
  `smtp_user` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT 'SMTP账号',
  `smtp_pass` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT 'SMTP密码或授权码（建议加密后保存）',
  `from_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT '发件人名称',
  `from_email` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT '发件人邮箱',
  `weight` int(11) NOT NULL DEFAULT 1 COMMENT '权重（值越大优先级越高）',
  `sort` int(11) NOT NULL DEFAULT 100 COMMENT '排序（值越小越靠前）',
  `daily_limit` int(11) NOT NULL DEFAULT 0 COMMENT '每日发送上限（0表示不限制）',
  `daily_sent` int(11) NOT NULL DEFAULT 0 COMMENT '当日已发送数量',
  `daily_reset_date` date NULL DEFAULT NULL COMMENT '当日计数重置日期',
  `status` tinyint(1) NOT NULL DEFAULT 1 COMMENT '状态：1启用 0禁用',
  `fail_streak` int(11) NOT NULL DEFAULT 0 COMMENT '连续失败次数',
  `cooldown_until` datetime NULL DEFAULT NULL COMMENT '熔断冷却截止时间',
  `last_used_at` datetime NULL DEFAULT NULL COMMENT '最近一次使用时间',
  `last_success_at` datetime NULL DEFAULT NULL COMMENT '最近一次成功时间',
  `last_fail_at` datetime NULL DEFAULT NULL COMMENT '最近一次失败时间',
  `last_error` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '最近一次失败原因',
  `remark` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_channel_user` (`channel_type`,`smtp_host`,`smtp_user`) USING BTREE,
  KEY `idx_status_sort` (`status`,`sort`) USING BTREE,
  KEY `idx_status_cooldown` (`status`,`cooldown_until`) USING BTREE,
  KEY `idx_last_used` (`last_used_at`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='通知账号池（平台邮箱池）' ROW_FORMAT=DYNAMIC;

/* =========================================================
   三、通知模板
   ========================================================= */

CREATE TABLE IF NOT EXISTS `qingka_wangke_tzmb` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '模板ID',
  `mb_code` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT '模板编码（唯一）',
  `mb_name` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT '模板名称',
  `event_key` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '绑定事件标识（可空）',
  `title_tpl` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT '标题模板（支持变量）',
  `content_tpl` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '内容模板（支持变量）',
  `channel_default` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT 'showdoc,email,tg' COMMENT '默认通道列表（逗号分隔）',
  `variables_demo` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '变量示例JSON',
  `enabled` tinyint(1) NOT NULL DEFAULT 1 COMMENT '是否启用：1启用 0禁用',
  `is_system` tinyint(1) NOT NULL DEFAULT 0 COMMENT '系统模板：1是 0否',
  `sort` int(11) NOT NULL DEFAULT 100 COMMENT '排序（值越小越靠前）',
  `remark` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '备注',
  `created_uid` int(11) NULL DEFAULT NULL COMMENT '创建人UID',
  `updated_uid` int(11) NULL DEFAULT NULL COMMENT '最后修改人UID',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_mb_code` (`mb_code`) USING BTREE,
  KEY `idx_enabled_sort` (`enabled`,`sort`) USING BTREE,
  KEY `idx_event_key` (`event_key`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='通知模板' ROW_FORMAT=DYNAMIC;

/* =========================================================
   四、通知任务（触发任务/群发任务）
   ========================================================= */

CREATE TABLE IF NOT EXISTS `qingka_wangke_tzrw` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '任务ID',
  `rw_no` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT '任务编号（唯一）',
  `rw_type` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'manual' COMMENT '任务类型：trigger触发/manual手动/broadcast群发',
  `trigger_event` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '触发事件标识（触发式任务用）',
  `mb_id` bigint(20) NULL DEFAULT NULL COMMENT '模板ID（可空）',
  `mb_snapshot_title` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '模板标题快照',
  `mb_snapshot_content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '模板内容快照',
  `target_type` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'multi_user' COMMENT '目标类型：all_agent全部代理/single_user单用户/multi_user多用户',
  `target_uids` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '目标UID列表（JSON数组）',
  `channel_list` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'showdoc,email,tg' COMMENT '发送通道列表（逗号分隔）',
  `payload_json` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '任务附加参数JSON',
  `status` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'pending' COMMENT '任务状态：pending待发/running发送中/completed完成/failed失败/canceled取消',
  `plan_total` int(11) NOT NULL DEFAULT 0 COMMENT '计划发送总数',
  `sent_success` int(11) NOT NULL DEFAULT 0 COMMENT '发送成功数',
  `sent_fail` int(11) NOT NULL DEFAULT 0 COMMENT '发送失败数',
  `sent_skip` int(11) NOT NULL DEFAULT 0 COMMENT '跳过发送数',
  `schedule_time` datetime NULL DEFAULT NULL COMMENT '计划执行时间（可空）',
  `start_time` datetime NULL DEFAULT NULL COMMENT '开始执行时间',
  `finish_time` datetime NULL DEFAULT NULL COMMENT '结束执行时间',
  `error_msg` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '任务错误信息',
  `created_uid` int(11) NULL DEFAULT NULL COMMENT '创建人UID',
  `created_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '创建人名称',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_rw_no` (`rw_no`) USING BTREE,
  KEY `idx_status_schedule` (`status`,`schedule_time`) USING BTREE,
  KEY `idx_created_uid_time` (`created_uid`,`created_at`) USING BTREE,
  KEY `idx_rw_type` (`rw_type`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='通知任务' ROW_FORMAT=DYNAMIC;

/* =========================================================
   五、通知日志（逐条发送明细）
   ========================================================= */

CREATE TABLE IF NOT EXISTS `qingka_wangke_tzlog` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '日志ID',
  `rw_id` bigint(20) NULL DEFAULT NULL COMMENT '任务ID',
  `rw_no` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '任务编号',
  `uid` int(11) NULL DEFAULT NULL COMMENT '接收用户UID',
  `user` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '接收用户账号',
  `channel` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT '发送通道：showdoc/email/tg',
  `receiver` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '接收地址（邮箱/ShowDoc地址/ChatID）',
  `zh_id` bigint(20) NULL DEFAULT NULL COMMENT '使用账号池ID（邮件通道）',
  `mb_id` bigint(20) NULL DEFAULT NULL COMMENT '模板ID',
  `title_text` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '发送标题',
  `content_text` mediumtext CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '发送内容',
  `request_payload` mediumtext CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '请求参数快照',
  `response_text` mediumtext CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '响应结果原文',
  `attempt_no` int(11) NOT NULL DEFAULT 1 COMMENT '重试次数（第几次尝试）',
  `status` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'failed' COMMENT '发送状态：success成功/failed失败/skipped跳过',
  `error_code` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '错误码',
  `error_message` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '错误信息',
  `send_time` datetime NULL DEFAULT NULL COMMENT '发送时间',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_rw_id` (`rw_id`) USING BTREE,
  KEY `idx_uid` (`uid`) USING BTREE,
  KEY `idx_channel_status` (`channel`,`status`) USING BTREE,
  KEY `idx_send_time` (`send_time`) USING BTREE,
  KEY `idx_zh_id` (`zh_id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='通知日志（逐条发送记录）' ROW_FORMAT=DYNAMIC;

SET FOREIGN_KEY_CHECKS = 1;
