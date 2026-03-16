/*
  在线商城单页功能数据库增量（MySQL 5.7）
  日期：2026-03-15
  说明：
  1) 新增商城相关 4 张表
  2) 为 qingka_wangke_order / qingka_wangke_pay 增加商城关联字段
  3) 补齐配置表默认键（仅插入缺失项，不覆盖已有值）
*/

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------
-- 1) 商城基础配置（按商户UID）
-- ----------------------------
CREATE TABLE IF NOT EXISTS `qingka_wangke_shop_config` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `uid` int(11) NOT NULL COMMENT '商户UID（通常为代理UID）',
  `shop_name` varchar(120) NOT NULL DEFAULT '' COMMENT '商城名称',
  `shop_notice` text COMMENT '商城公告',
  `shop_logo` varchar(255) DEFAULT NULL COMMENT '商城LOGO地址',
  `shop_banner` varchar(255) DEFAULT NULL COMMENT '商城头图地址',
  `open_status` tinyint(1) NOT NULL DEFAULT 1 COMMENT '商城开关 1开0关',
  `add_rate` decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '商城加价系数（兼容onlineStore_add）',
  `trd_notify` tinyint(1) NOT NULL DEFAULT 1 COMMENT '第三方通知开关（兼容onlineStore_trdltz）',
  `pay_api_url` varchar(255) DEFAULT NULL COMMENT '支付API地址',
  `pay_pid` varchar(80) DEFAULT NULL COMMENT '支付PID',
  `pay_key` varchar(255) DEFAULT NULL COMMENT '支付KEY（建议加密保存）',
  `pay_methods` varchar(120) NOT NULL DEFAULT 'alipay,wxpay' COMMENT '支付方式，逗号分隔',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_uid` (`uid`),
  KEY `idx_open_status` (`open_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='在线商城基础配置';

-- ----------------------------
-- 2) 商城商品池
-- ----------------------------
CREATE TABLE IF NOT EXISTS `qingka_wangke_shop_goods` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `uid` int(11) NOT NULL COMMENT '商户UID',
  `cid` int(11) NOT NULL COMMENT '本地商品CID（qingka_wangke_class.cid）',
  `goods_title` varchar(255) NOT NULL DEFAULT '' COMMENT '商城展示标题',
  `goods_desc` text COMMENT '商城展示说明',
  `cover_url` varchar(255) DEFAULT NULL COMMENT '封面图',
  `cost_price` decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '成本价快照',
  `sale_price` decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '商城售价',
  `stock` int(11) NOT NULL DEFAULT -1 COMMENT '库存，-1表示不限',
  `sales_count` int(11) NOT NULL DEFAULT 0 COMMENT '销量累计',
  `sort` int(11) NOT NULL DEFAULT 100 COMMENT '排序，越小越靠前',
  `status` tinyint(1) NOT NULL DEFAULT 1 COMMENT '状态 1上架 0下架',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_uid_cid` (`uid`,`cid`),
  KEY `idx_uid_status_sort` (`uid`,`status`,`sort`),
  KEY `idx_cid` (`cid`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='在线商城商品池';

-- ----------------------------
-- 3) 客户链接
-- ----------------------------
CREATE TABLE IF NOT EXISTS `qingka_wangke_shop_links` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `uid` int(11) NOT NULL COMMENT '商户UID',
  `link_code` varchar(32) NOT NULL DEFAULT '' COMMENT '链接码（唯一）',
  `link_name` varchar(120) NOT NULL DEFAULT '' COMMENT '链接名称',
  `customer_name` varchar(100) DEFAULT NULL COMMENT '客户名称',
  `customer_contact` varchar(100) DEFAULT NULL COMMENT '客户联系方式',
  `status` tinyint(1) NOT NULL DEFAULT 1 COMMENT '状态 1启用 0停用',
  `visit_count` int(11) NOT NULL DEFAULT 0 COMMENT '访问次数',
  `last_visit_at` datetime DEFAULT NULL COMMENT '最后访问时间',
  `expire_at` datetime DEFAULT NULL COMMENT '到期时间',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_link_code` (`link_code`),
  KEY `idx_uid_status` (`uid`,`status`),
  KEY `idx_expire_at` (`expire_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='在线商城客户链接';

-- ----------------------------
-- 4) 商城支付记录
-- ----------------------------
CREATE TABLE IF NOT EXISTS `qingka_wangke_shop_pay_records` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `merchant_uid` int(11) NOT NULL COMMENT '商户UID',
  `shop_order_no` varchar(64) NOT NULL DEFAULT '' COMMENT '商城订单号（业务单号）',
  `pay_order_no` varchar(64) DEFAULT NULL COMMENT '支付单号（对接支付回执）',
  `pay_order_id` int(11) DEFAULT NULL COMMENT '关联 qingka_wangke_pay.oid',
  `order_id` int(11) DEFAULT NULL COMMENT '关联 qingka_wangke_order.oid',
  `link_id` bigint(20) DEFAULT NULL COMMENT '关联 qingka_wangke_shop_links.id',
  `link_code` varchar(32) DEFAULT NULL COMMENT '链接码快照',
  `customer_name` varchar(100) DEFAULT NULL COMMENT '客户名快照',
  `pay_account` varchar(200) DEFAULT NULL COMMENT '付款账号/付款人',
  `pay_type` varchar(32) DEFAULT NULL COMMENT '支付方式 alipay/wxpay/qqpay/usdt',
  `amount` decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '订单金额',
  `pay_amount` decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '实付金额',
  `pay_status` tinyint(1) NOT NULL DEFAULT 0 COMMENT '支付状态 0待支付 1成功 2失败 3退款',
  `paid_at` datetime DEFAULT NULL COMMENT '支付时间',
  `notify_raw` text COMMENT '回调原文',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_shop_order_no` (`shop_order_no`),
  KEY `idx_merchant_status` (`merchant_uid`,`pay_status`),
  KEY `idx_link_id` (`link_id`),
  KEY `idx_paid_at` (`paid_at`),
  KEY `idx_pay_order_id` (`pay_order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='在线商城支付记录';

-- ----------------------------
-- 5) 旧表新增字段（仅在不存在时新增）
-- ----------------------------
SET @db_name := DATABASE();

-- qingka_wangke_order.shop_order_no
SET @col_exists := (
  SELECT COUNT(1) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA=@db_name AND TABLE_NAME='qingka_wangke_order' AND COLUMN_NAME='shop_order_no'
);
SET @sql := IF(@col_exists=0,
  'ALTER TABLE `qingka_wangke_order` ADD COLUMN `shop_order_no` varchar(64) DEFAULT NULL COMMENT ''商城订单号'' AFTER `pushShowdocStatus`',
  'SELECT ''skip order.shop_order_no'''
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- qingka_wangke_order.shop_source
SET @col_exists := (
  SELECT COUNT(1) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA=@db_name AND TABLE_NAME='qingka_wangke_order' AND COLUMN_NAME='shop_source'
);
SET @sql := IF(@col_exists=0,
  'ALTER TABLE `qingka_wangke_order` ADD COLUMN `shop_source` tinyint(1) NOT NULL DEFAULT 0 COMMENT ''订单来源 0普通 1商城'' AFTER `shop_order_no`',
  'SELECT ''skip order.shop_source'''
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- qingka_wangke_order.shop_link_id
SET @col_exists := (
  SELECT COUNT(1) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA=@db_name AND TABLE_NAME='qingka_wangke_order' AND COLUMN_NAME='shop_link_id'
);
SET @sql := IF(@col_exists=0,
  'ALTER TABLE `qingka_wangke_order` ADD COLUMN `shop_link_id` bigint(20) DEFAULT NULL COMMENT ''商城客户链接ID'' AFTER `shop_source`',
  'SELECT ''skip order.shop_link_id'''
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- qingka_wangke_order.shop_goods_id
SET @col_exists := (
  SELECT COUNT(1) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA=@db_name AND TABLE_NAME='qingka_wangke_order' AND COLUMN_NAME='shop_goods_id'
);
SET @sql := IF(@col_exists=0,
  'ALTER TABLE `qingka_wangke_order` ADD COLUMN `shop_goods_id` bigint(20) DEFAULT NULL COMMENT ''商城商品ID'' AFTER `shop_link_id`',
  'SELECT ''skip order.shop_goods_id'''
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- qingka_wangke_order.shop_merchant_uid
SET @col_exists := (
  SELECT COUNT(1) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA=@db_name AND TABLE_NAME='qingka_wangke_order' AND COLUMN_NAME='shop_merchant_uid'
);
SET @sql := IF(@col_exists=0,
  'ALTER TABLE `qingka_wangke_order` ADD COLUMN `shop_merchant_uid` int(11) DEFAULT NULL COMMENT ''商城商户UID'' AFTER `shop_goods_id`',
  'SELECT ''skip order.shop_merchant_uid'''
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- qingka_wangke_order 索引
SET @idx_exists := (
  SELECT COUNT(1) FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA=@db_name AND TABLE_NAME='qingka_wangke_order' AND INDEX_NAME='idx_shop_order_no'
);
SET @sql := IF(@idx_exists=0,
  'ALTER TABLE `qingka_wangke_order` ADD INDEX `idx_shop_order_no` (`shop_order_no`)',
  'SELECT ''skip idx_shop_order_no'''
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @idx_exists := (
  SELECT COUNT(1) FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA=@db_name AND TABLE_NAME='qingka_wangke_order' AND INDEX_NAME='idx_shop_source'
);
SET @sql := IF(@idx_exists=0,
  'ALTER TABLE `qingka_wangke_order` ADD INDEX `idx_shop_source` (`shop_source`)',
  'SELECT ''skip idx_shop_source'''
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @idx_exists := (
  SELECT COUNT(1) FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA=@db_name AND TABLE_NAME='qingka_wangke_order' AND INDEX_NAME='idx_shop_merchant_uid'
);
SET @sql := IF(@idx_exists=0,
  'ALTER TABLE `qingka_wangke_order` ADD INDEX `idx_shop_merchant_uid` (`shop_merchant_uid`)',
  'SELECT ''skip idx_shop_merchant_uid'''
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- qingka_wangke_pay.biz_type
SET @col_exists := (
  SELECT COUNT(1) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA=@db_name AND TABLE_NAME='qingka_wangke_pay' AND COLUMN_NAME='biz_type'
);
SET @sql := IF(@col_exists=0,
  'ALTER TABLE `qingka_wangke_pay` ADD COLUMN `biz_type` varchar(32) NOT NULL DEFAULT ''recharge'' COMMENT ''业务类型 recharge/shop'' AFTER `payUser`',
  'SELECT ''skip pay.biz_type'''
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- qingka_wangke_pay.biz_order_no
SET @col_exists := (
  SELECT COUNT(1) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA=@db_name AND TABLE_NAME='qingka_wangke_pay' AND COLUMN_NAME='biz_order_no'
);
SET @sql := IF(@col_exists=0,
  'ALTER TABLE `qingka_wangke_pay` ADD COLUMN `biz_order_no` varchar(64) DEFAULT NULL COMMENT ''业务订单号'' AFTER `biz_type`',
  'SELECT ''skip pay.biz_order_no'''
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- qingka_wangke_pay.merchant_uid
SET @col_exists := (
  SELECT COUNT(1) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA=@db_name AND TABLE_NAME='qingka_wangke_pay' AND COLUMN_NAME='merchant_uid'
);
SET @sql := IF(@col_exists=0,
  'ALTER TABLE `qingka_wangke_pay` ADD COLUMN `merchant_uid` int(11) DEFAULT NULL COMMENT ''商城商户UID'' AFTER `biz_order_no`',
  'SELECT ''skip pay.merchant_uid'''
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- qingka_wangke_pay.shop_link_id
SET @col_exists := (
  SELECT COUNT(1) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA=@db_name AND TABLE_NAME='qingka_wangke_pay' AND COLUMN_NAME='shop_link_id'
);
SET @sql := IF(@col_exists=0,
  'ALTER TABLE `qingka_wangke_pay` ADD COLUMN `shop_link_id` bigint(20) DEFAULT NULL COMMENT ''商城客户链接ID'' AFTER `merchant_uid`',
  'SELECT ''skip pay.shop_link_id'''
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- qingka_wangke_pay.shop_goods_id
SET @col_exists := (
  SELECT COUNT(1) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA=@db_name AND TABLE_NAME='qingka_wangke_pay' AND COLUMN_NAME='shop_goods_id'
);
SET @sql := IF(@col_exists=0,
  'ALTER TABLE `qingka_wangke_pay` ADD COLUMN `shop_goods_id` bigint(20) DEFAULT NULL COMMENT ''商城商品ID'' AFTER `shop_link_id`',
  'SELECT ''skip pay.shop_goods_id'''
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- qingka_wangke_pay 索引
SET @idx_exists := (
  SELECT COUNT(1) FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA=@db_name AND TABLE_NAME='qingka_wangke_pay' AND INDEX_NAME='idx_pay_biz_type'
);
SET @sql := IF(@idx_exists=0,
  'ALTER TABLE `qingka_wangke_pay` ADD INDEX `idx_pay_biz_type` (`biz_type`)',
  'SELECT ''skip idx_pay_biz_type'''
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @idx_exists := (
  SELECT COUNT(1) FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA=@db_name AND TABLE_NAME='qingka_wangke_pay' AND INDEX_NAME='idx_pay_biz_order_no'
);
SET @sql := IF(@idx_exists=0,
  'ALTER TABLE `qingka_wangke_pay` ADD INDEX `idx_pay_biz_order_no` (`biz_order_no`)',
  'SELECT ''skip idx_pay_biz_order_no'''
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @idx_exists := (
  SELECT COUNT(1) FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA=@db_name AND TABLE_NAME='qingka_wangke_pay' AND INDEX_NAME='idx_pay_merchant_uid'
);
SET @sql := IF(@idx_exists=0,
  'ALTER TABLE `qingka_wangke_pay` ADD INDEX `idx_pay_merchant_uid` (`merchant_uid`)',
  'SELECT ''skip idx_pay_merchant_uid'''
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ----------------------------
-- 6) 配置表默认键（只补缺失，不覆盖已有值）
-- ----------------------------
INSERT IGNORE INTO `qingka_wangke_config` (`v`, `k`) VALUES ('onlineStore_open', '1');
INSERT IGNORE INTO `qingka_wangke_config` (`v`, `k`) VALUES ('onlineStore_add', '2');
INSERT IGNORE INTO `qingka_wangke_config` (`v`, `k`) VALUES ('onlineStore_trdltz', '1');
INSERT IGNORE INTO `qingka_wangke_config` (`v`, `k`) VALUES ('onlineStore_name', '在线商城');
INSERT IGNORE INTO `qingka_wangke_config` (`v`, `k`) VALUES ('onlineStore_notice', '欢迎使用在线商城');
INSERT IGNORE INTO `qingka_wangke_config` (`v`, `k`) VALUES ('onlineStore_pay_methods', 'alipay,wxpay');
INSERT IGNORE INTO `qingka_wangke_config` (`v`, `k`) VALUES ('onlineStore_pay_api', '');
INSERT IGNORE INTO `qingka_wangke_config` (`v`, `k`) VALUES ('onlineStore_pay_pid', '');
INSERT IGNORE INTO `qingka_wangke_config` (`v`, `k`) VALUES ('onlineStore_pay_key', '');

SET FOREIGN_KEY_CHECKS = 1;
