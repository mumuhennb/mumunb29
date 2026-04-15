SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- =========================================================
-- LWXD / YYLW MVP schema
-- Can be executed directly in Navicat (idempotent)
-- =========================================================

CREATE TABLE IF NOT EXISTS `youyou_price_config` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `service_type` varchar(50) NOT NULL COMMENT '服务类型: paper/rewrite_text/rewrite_document/polish_text/polish_document',
  `service_name` varchar(100) NOT NULL COMMENT '服务名称',
  `base_price` decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '基础单价',
  `status` tinyint(1) NOT NULL DEFAULT 1 COMMENT '状态:1启用 0禁用',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `created_at` datetime DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_service_type` (`service_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='优优论文价格配置表';

CREATE TABLE IF NOT EXISTS `youyou_paper_order` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `uid` int(11) NOT NULL COMMENT '用户UID',
  `task_id` varchar(120) NOT NULL COMMENT '上游任务ID或本地任务ID',
  `task_type` varchar(20) NOT NULL DEFAULT 'paper' COMMENT '任务类型: paper/rewrite/polish',
  `mode` varchar(20) NOT NULL DEFAULT 'text' COMMENT '提交模式: text/document',
  `title` varchar(255) NOT NULL COMMENT '标题',
  `major` varchar(100) DEFAULT NULL COMMENT '专业',
  `requirements` text DEFAULT NULL COMMENT '需求描述',
  `word_count` int(11) NOT NULL DEFAULT 0 COMMENT '字数',
  `source_file_name` varchar(255) DEFAULT NULL COMMENT '上传文件名(文档模式)',
  `product_type` varchar(50) DEFAULT NULL COMMENT '计费项类型',
  `product_name` varchar(100) DEFAULT NULL COMMENT '计费项名称',
  `base_price` decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '基础单价',
  `final_price` decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '最终扣费',
  `status` varchar(30) NOT NULL DEFAULT 'processing' COMMENT '状态: processing/completed/failed/mock_pending',
  `progress` int(11) NOT NULL DEFAULT 0 COMMENT '进度百分比',
  `message` varchar(255) DEFAULT NULL COMMENT '状态消息',
  `result_url` varchar(500) DEFAULT NULL COMMENT '结果下载地址(可空)',
  `is_refunded` tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否已退款: 1是 0否',
  `payload_json` longtext DEFAULT NULL COMMENT '提交参数快照(JSON)',
  `upstream_raw` longtext DEFAULT NULL COMMENT '上游响应快照(JSON)',
  `created_at` datetime DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `completed_at` datetime DEFAULT NULL COMMENT '完成时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_task_id` (`task_id`),
  KEY `idx_uid` (`uid`),
  KEY `idx_task_type_status` (`task_type`,`status`),
  KEY `idx_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='优优论文任务订单表';

CREATE TABLE IF NOT EXISTS `youyou_deduct_log` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `uid` int(11) NOT NULL COMMENT '用户UID',
  `order_id` int(11) DEFAULT NULL COMMENT '关联订单ID',
  `task_id` varchar(120) DEFAULT NULL COMMENT '任务ID',
  `task_type` varchar(20) DEFAULT NULL COMMENT '任务类型',
  `deduct_amount` decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '扣费金额',
  `balance_before` decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '扣费前余额',
  `balance_after` decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '扣费后余额',
  `status` varchar(20) NOT NULL DEFAULT 'success' COMMENT '状态',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `created_at` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_uid` (`uid`),
  KEY `idx_order_id` (`order_id`),
  KEY `idx_task_id` (`task_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='优优论文扣费流水';

CREATE TABLE IF NOT EXISTS `youyou_refund_log` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `deduct_log_id` int(11) DEFAULT NULL COMMENT '对应扣费流水ID',
  `uid` int(11) NOT NULL COMMENT '用户UID',
  `order_id` int(11) DEFAULT NULL COMMENT '关联订单ID',
  `refund_amount` decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '退款金额',
  `balance_before` decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '退款前余额',
  `balance_after` decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '退款后余额',
  `reason` varchar(255) DEFAULT NULL COMMENT '退款原因',
  `created_at` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_uid` (`uid`),
  KEY `idx_order_id` (`order_id`),
  KEY `idx_deduct_log_id` (`deduct_log_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='优优论文退款流水';

INSERT INTO `youyou_price_config` (`service_type`, `service_name`, `base_price`, `status`, `remark`)
VALUES
  ('paper', '论文生成', 1.20, 1, '按每1000字计费'),
  ('rewrite_text', '文本改写', 0.50, 1, '按每1000字计费'),
  ('rewrite_document', '文档改写', 1.00, 1, '按每次计费'),
  ('polish_text', '文本润色', 1.20, 1, '按每1000字计费'),
  ('polish_document', '文档润色', 1.20, 1, '按每次计费')
ON DUPLICATE KEY UPDATE
  `service_name` = VALUES(`service_name`),
  `base_price` = VALUES(`base_price`),
  `status` = VALUES(`status`),
  `remark` = VALUES(`remark`),
  `updated_at` = NOW();

-- Optional upstream config hint:
-- add one row in qingka_wangke_huoyuan with pt='yylw' or pt='youyou',
-- set url to upstream base url or ajax.php url, token if required.

SET FOREIGN_KEY_CHECKS = 1;
