/*
  回滚脚本：撤销 20260315_online_store_single_page.sql 的变更（MySQL 5.7）
  说明：
  1) 删除在线商城相关表
  2) 回滚 qingka_wangke_order / qingka_wangke_pay 新增字段与索引
  3) 删除 onlineStore_* 新增配置键（保留旧版已存在的 onlineStore_open/add/trdltz）
  4) 额外清理 Java 版本自动创建的 shop_wallet / shop_withdraw
*/

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;
SET @db_name := DATABASE();

-- ----------------------------
-- 1) 删除在线商城相关表（含代码自动创建的两张表）
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_shop_pay_records`;
DROP TABLE IF EXISTS `qingka_wangke_shop_links`;
DROP TABLE IF EXISTS `qingka_wangke_shop_goods`;
DROP TABLE IF EXISTS `qingka_wangke_shop_config`;
DROP TABLE IF EXISTS `qingka_wangke_shop_withdraw`;
DROP TABLE IF EXISTS `qingka_wangke_shop_wallet`;

-- ----------------------------
-- 2) 回滚 qingka_wangke_order 新增索引
-- ----------------------------
SET @idx_exists := (
  SELECT COUNT(1) FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA=@db_name AND TABLE_NAME='qingka_wangke_order' AND INDEX_NAME='idx_shop_order_no'
);
SET @sql := IF(@idx_exists>0,
  'ALTER TABLE `qingka_wangke_order` DROP INDEX `idx_shop_order_no`',
  'SELECT ''skip drop idx_shop_order_no'''
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @idx_exists := (
  SELECT COUNT(1) FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA=@db_name AND TABLE_NAME='qingka_wangke_order' AND INDEX_NAME='idx_shop_source'
);
SET @sql := IF(@idx_exists>0,
  'ALTER TABLE `qingka_wangke_order` DROP INDEX `idx_shop_source`',
  'SELECT ''skip drop idx_shop_source'''
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @idx_exists := (
  SELECT COUNT(1) FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA=@db_name AND TABLE_NAME='qingka_wangke_order' AND INDEX_NAME='idx_shop_merchant_uid'
);
SET @sql := IF(@idx_exists>0,
  'ALTER TABLE `qingka_wangke_order` DROP INDEX `idx_shop_merchant_uid`',
  'SELECT ''skip drop idx_shop_merchant_uid'''
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ----------------------------
-- 3) 回滚 qingka_wangke_order 新增字段
-- ----------------------------
SET @col_exists := (
  SELECT COUNT(1) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA=@db_name AND TABLE_NAME='qingka_wangke_order' AND COLUMN_NAME='shop_merchant_uid'
);
SET @sql := IF(@col_exists>0,
  'ALTER TABLE `qingka_wangke_order` DROP COLUMN `shop_merchant_uid`',
  'SELECT ''skip drop order.shop_merchant_uid'''
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col_exists := (
  SELECT COUNT(1) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA=@db_name AND TABLE_NAME='qingka_wangke_order' AND COLUMN_NAME='shop_goods_id'
);
SET @sql := IF(@col_exists>0,
  'ALTER TABLE `qingka_wangke_order` DROP COLUMN `shop_goods_id`',
  'SELECT ''skip drop order.shop_goods_id'''
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col_exists := (
  SELECT COUNT(1) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA=@db_name AND TABLE_NAME='qingka_wangke_order' AND COLUMN_NAME='shop_link_id'
);
SET @sql := IF(@col_exists>0,
  'ALTER TABLE `qingka_wangke_order` DROP COLUMN `shop_link_id`',
  'SELECT ''skip drop order.shop_link_id'''
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col_exists := (
  SELECT COUNT(1) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA=@db_name AND TABLE_NAME='qingka_wangke_order' AND COLUMN_NAME='shop_source'
);
SET @sql := IF(@col_exists>0,
  'ALTER TABLE `qingka_wangke_order` DROP COLUMN `shop_source`',
  'SELECT ''skip drop order.shop_source'''
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col_exists := (
  SELECT COUNT(1) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA=@db_name AND TABLE_NAME='qingka_wangke_order' AND COLUMN_NAME='shop_order_no'
);
SET @sql := IF(@col_exists>0,
  'ALTER TABLE `qingka_wangke_order` DROP COLUMN `shop_order_no`',
  'SELECT ''skip drop order.shop_order_no'''
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ----------------------------
-- 4) 回滚 qingka_wangke_pay 新增索引
-- ----------------------------
SET @idx_exists := (
  SELECT COUNT(1) FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA=@db_name AND TABLE_NAME='qingka_wangke_pay' AND INDEX_NAME='idx_pay_biz_type'
);
SET @sql := IF(@idx_exists>0,
  'ALTER TABLE `qingka_wangke_pay` DROP INDEX `idx_pay_biz_type`',
  'SELECT ''skip drop idx_pay_biz_type'''
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @idx_exists := (
  SELECT COUNT(1) FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA=@db_name AND TABLE_NAME='qingka_wangke_pay' AND INDEX_NAME='idx_pay_biz_order_no'
);
SET @sql := IF(@idx_exists>0,
  'ALTER TABLE `qingka_wangke_pay` DROP INDEX `idx_pay_biz_order_no`',
  'SELECT ''skip drop idx_pay_biz_order_no'''
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @idx_exists := (
  SELECT COUNT(1) FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA=@db_name AND TABLE_NAME='qingka_wangke_pay' AND INDEX_NAME='idx_pay_merchant_uid'
);
SET @sql := IF(@idx_exists>0,
  'ALTER TABLE `qingka_wangke_pay` DROP INDEX `idx_pay_merchant_uid`',
  'SELECT ''skip drop idx_pay_merchant_uid'''
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ----------------------------
-- 5) 回滚 qingka_wangke_pay 新增字段
-- ----------------------------
SET @col_exists := (
  SELECT COUNT(1) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA=@db_name AND TABLE_NAME='qingka_wangke_pay' AND COLUMN_NAME='shop_goods_id'
);
SET @sql := IF(@col_exists>0,
  'ALTER TABLE `qingka_wangke_pay` DROP COLUMN `shop_goods_id`',
  'SELECT ''skip drop pay.shop_goods_id'''
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col_exists := (
  SELECT COUNT(1) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA=@db_name AND TABLE_NAME='qingka_wangke_pay' AND COLUMN_NAME='shop_link_id'
);
SET @sql := IF(@col_exists>0,
  'ALTER TABLE `qingka_wangke_pay` DROP COLUMN `shop_link_id`',
  'SELECT ''skip drop pay.shop_link_id'''
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col_exists := (
  SELECT COUNT(1) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA=@db_name AND TABLE_NAME='qingka_wangke_pay' AND COLUMN_NAME='merchant_uid'
);
SET @sql := IF(@col_exists>0,
  'ALTER TABLE `qingka_wangke_pay` DROP COLUMN `merchant_uid`',
  'SELECT ''skip drop pay.merchant_uid'''
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col_exists := (
  SELECT COUNT(1) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA=@db_name AND TABLE_NAME='qingka_wangke_pay' AND COLUMN_NAME='biz_order_no'
);
SET @sql := IF(@col_exists>0,
  'ALTER TABLE `qingka_wangke_pay` DROP COLUMN `biz_order_no`',
  'SELECT ''skip drop pay.biz_order_no'''
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col_exists := (
  SELECT COUNT(1) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA=@db_name AND TABLE_NAME='qingka_wangke_pay' AND COLUMN_NAME='biz_type'
);
SET @sql := IF(@col_exists>0,
  'ALTER TABLE `qingka_wangke_pay` DROP COLUMN `biz_type`',
  'SELECT ''skip drop pay.biz_type'''
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ----------------------------
-- 6) 删除在线商城新增配置键
-- 注意：onlineStore_open / onlineStore_add / onlineStore_trdltz 在旧库已存在，这里不删除
-- ----------------------------
DELETE FROM `qingka_wangke_config`
WHERE `v` IN (
  'onlineStore_name',
  'onlineStore_notice',
  'onlineStore_pay_methods',
  'onlineStore_pay_api',
  'onlineStore_pay_pid',
  'onlineStore_pay_key'
);

SET FOREIGN_KEY_CHECKS = 1;
