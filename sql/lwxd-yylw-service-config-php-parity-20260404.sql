/*
  LWXD/YYLW - PHP parity service config seed
  Date: 2026-04-04
  Goal:
  1) ensure all YYLW service_type pricing rows exist
  2) align status and naming for 8-tab runtime coverage
*/

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

CREATE TABLE IF NOT EXISTS `youyou_price_config` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `service_type` varchar(64) NOT NULL,
  `service_name` varchar(128) NOT NULL,
  `base_price` decimal(10,2) NOT NULL DEFAULT '0.00',
  `status` tinyint(1) NOT NULL DEFAULT '1',
  `remark` varchar(255) DEFAULT NULL,
  `created_at` datetime DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_service_type` (`service_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO `youyou_price_config` (`service_type`, `service_name`, `base_price`, `status`, `remark`) VALUES
  ('paper', 'Paper Writing', 5.00, 1, 'per 1000 words'),
  ('rewrite_text', 'Dedup Rewrite Text', 0.50, 1, 'per 1000 words'),
  ('rewrite_document', 'Dedup Rewrite Document', 1.00, 1, 'per 1000 words'),
  ('polish_text', 'Polish Text', 1.20, 1, 'per 1000 words'),
  ('polish_document', 'Polish Document', 1.20, 1, 'per 1000 words'),
  ('taskbook', 'Taskbook', 2.00, 1, 'per task'),
  ('proposal', 'Proposal', 3.00, 1, 'per task'),
  ('format', 'Formatting', 3.00, 1, 'per task'),
  ('literature_review', 'Literature Review', 4.00, 1, 'per 1000 words'),
  ('ppt', 'Defense PPT', 6.00, 1, 'per task'),
  ('internship_log', 'Internship Log', 1.00, 1, 'per item'),
  ('internship_weekly', 'Internship Weekly', 1.00, 1, 'per item'),
  ('internship_report_3000', 'Internship Report 3000', 3.00, 1, 'per task'),
  ('internship_report_5000', 'Internship Report 5000', 5.00, 1, 'per task')
ON DUPLICATE KEY UPDATE
  `service_name` = VALUES(`service_name`),
  `base_price` = VALUES(`base_price`),
  `status` = VALUES(`status`),
  `remark` = VALUES(`remark`);

SELECT service_type, service_name, base_price, status
FROM youyou_price_config
WHERE service_type IN (
  'paper','rewrite_text','rewrite_document','polish_text','polish_document',
  'taskbook','proposal','format','literature_review','ppt',
  'internship_log','internship_weekly','internship_report_3000','internship_report_5000'
)
ORDER BY service_type;

SET FOREIGN_KEY_CHECKS = 1;