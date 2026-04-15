/*
  LWXD/YYLW - hypz price source unify
  Date: 2026-04-05
  Goal:
  1) keep `/xtgl/sppz/hypz` as the single management入口
  2) keep `youyou_price_config` as runtime single source of truth
  3) ensure 8 core service rows exist without覆盖已配置价格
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
  ('paper', '论文生成', 5.00, 1, '按每1000字计费'),
  ('rewrite_text', '文本改写', 0.50, 1, '按每1000字计费'),
  ('rewrite_document', '文档改写', 1.00, 1, '按每次计费'),
  ('polish_text', '文本润色', 1.20, 1, '按每1000字计费'),
  ('polish_document', '文档润色', 1.20, 1, '按每次计费'),
  ('taskbook', '任务书', 2.00, 1, '按每次计费'),
  ('proposal', '开题报告', 3.00, 1, '按每次计费'),
  ('reduce_aigc', 'AIGC降痕', 1.50, 1, '按每次计费')
ON DUPLICATE KEY UPDATE
  `service_name` = VALUES(`service_name`),
  `remark` = VALUES(`remark`),
  `updated_at` = CURRENT_TIMESTAMP;

SELECT id, service_type, service_name, base_price, status, updated_at
FROM youyou_price_config
WHERE service_type IN (
  'paper',
  'rewrite_text',
  'rewrite_document',
  'polish_text',
  'polish_document',
  'taskbook',
  'proposal',
  'reduce_aigc'
)
ORDER BY id ASC;

SET FOREIGN_KEY_CHECKS = 1;
