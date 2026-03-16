-- 任务中心明细表升级：新增独立变化字段（幂等）

SET @ddl = IF(
  (SELECT COUNT(*) FROM information_schema.COLUMNS
   WHERE TABLE_SCHEMA = DATABASE()
     AND TABLE_NAME = 'qingka_wangke_rw_rzmx'
     AND COLUMN_NAME = 'status') = 0,
  "ALTER TABLE `qingka_wangke_rw_rzmx` ADD COLUMN `status` tinyint(1) NOT NULL DEFAULT 0 COMMENT '变化展示状态：1=有变化 0=无变化' AFTER `nr`",
  "SELECT 1"
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = IF(
  (SELECT COUNT(*) FROM information_schema.COLUMNS
   WHERE TABLE_SCHEMA = DATABASE()
     AND TABLE_NAME = 'qingka_wangke_rw_rzmx'
     AND COLUMN_NAME = 'order_status') = 0,
  "ALTER TABLE `qingka_wangke_rw_rzmx` ADD COLUMN `order_status` varchar(255) NOT NULL DEFAULT '' COMMENT '订单状态（变化后）' AFTER `status`",
  "SELECT 1"
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = IF(
  (SELECT COUNT(*) FROM information_schema.COLUMNS
   WHERE TABLE_SCHEMA = DATABASE()
     AND TABLE_NAME = 'qingka_wangke_rw_rzmx'
     AND COLUMN_NAME = 'order_process') = 0,
  "ALTER TABLE `qingka_wangke_rw_rzmx` ADD COLUMN `order_process` varchar(255) NOT NULL DEFAULT '' COMMENT '订单进度（变化后）' AFTER `order_status`",
  "SELECT 1"
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = IF(
  (SELECT COUNT(*) FROM information_schema.COLUMNS
   WHERE TABLE_SCHEMA = DATABASE()
     AND TABLE_NAME = 'qingka_wangke_rw_rzmx'
     AND COLUMN_NAME = 'order_remarks') = 0,
  "ALTER TABLE `qingka_wangke_rw_rzmx` ADD COLUMN `order_remarks` text COMMENT '订单日志（变化后）' AFTER `order_process`",
  "SELECT 1"
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = IF(
  (SELECT COUNT(*) FROM information_schema.STATISTICS
   WHERE TABLE_SCHEMA = DATABASE()
     AND TABLE_NAME = 'qingka_wangke_rw_rzmx'
     AND INDEX_NAME = 'idx_rzid_status') = 0,
  "CREATE INDEX `idx_rzid_status` ON `qingka_wangke_rw_rzmx` (`rzid`, `status`)",
  "SELECT 1"
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = IF(
  (SELECT COUNT(*) FROM information_schema.STATISTICS
   WHERE TABLE_SCHEMA = DATABASE()
     AND TABLE_NAME = 'qingka_wangke_rw_rzmx'
     AND INDEX_NAME = 'idx_ddid_status') = 0,
  "CREATE INDEX `idx_ddid_status` ON `qingka_wangke_rw_rzmx` (`ddid`, `status`)",
  "SELECT 1"
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

