/*
  LWXD/YYLW - price config dedup + unique key hardening
  Date: 2026-04-05
  Goal:
  1) remove duplicated service_type rows, keep latest id
  2) ensure unique key uk_service_type(service_type)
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
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DELETE p_old
FROM youyou_price_config p_old
INNER JOIN youyou_price_config p_new
  ON p_old.service_type = p_new.service_type
  AND p_old.id < p_new.id;

SET @has_uk := (
  SELECT COUNT(1)
  FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'youyou_price_config'
    AND INDEX_NAME = 'uk_service_type'
);

SET @ddl := IF(
  @has_uk > 0,
  'SELECT ''uk_service_type exists'' AS note',
  'ALTER TABLE `youyou_price_config` ADD UNIQUE KEY `uk_service_type` (`service_type`)'
);

PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SELECT id, service_type, service_name, base_price, status, updated_at
FROM youyou_price_config
ORDER BY id ASC;

SET FOREIGN_KEY_CHECKS = 1;
