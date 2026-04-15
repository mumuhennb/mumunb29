/*
  优优论文服务配置初始化脚本
  说明:
  1) 适用于 MySQL 5.7+
  2) 可重复执行（ON DUPLICATE KEY UPDATE）
*/

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

CREATE TABLE IF NOT EXISTS `youyou_price_config` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `service_type` varchar(50) NOT NULL COMMENT '服务Key',
  `service_name` varchar(100) NOT NULL COMMENT '服务名称',
  `base_price` decimal(10,2) NOT NULL DEFAULT '0.00' COMMENT '基础价格',
  `status` tinyint(1) NOT NULL DEFAULT '1' COMMENT '状态:1启用 0停用',
  `remark` varchar(255) DEFAULT NULL,
  `created_at` datetime DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_service_type` (`service_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO `youyou_price_config` (`service_type`, `service_name`, `base_price`, `status`)
VALUES
  ('paper', '论文生成', 5.00, 1),
  ('taskbook', '任务书', 2.00, 1),
  ('proposal', '开题报告', 3.00, 1),
  ('reduce_aigc', 'AIGC降痕', 1.50, 1)
ON DUPLICATE KEY UPDATE
  `service_name` = VALUES(`service_name`),
  `base_price` = VALUES(`base_price`),
  `status` = VALUES(`status`);

SET FOREIGN_KEY_CHECKS = 1;
