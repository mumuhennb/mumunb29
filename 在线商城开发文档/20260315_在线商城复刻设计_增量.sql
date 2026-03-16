/*
  20260315_在线商城复刻设计_增量.sql
  适用：MySQL 5.7
  目标：
  1) 新增在线商城核心表
  2) 扩展 qingka_wangke_order / qingka_wangke_pay 字段
  3) 补齐 onlineStore 与提现配置
  4) 菜单修复：在线商城为一级目录 /zxcz
*/

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- =====================================================
-- A. 在线商城核心表
-- =====================================================

-- A1) 商户配置（复刻 pear_shop_shezhi）
CREATE TABLE IF NOT EXISTS `qingka_wangke_shop_shezhi` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `uid` int(11) NOT NULL COMMENT '商户UID',
  `yqm` varchar(64) NOT NULL DEFAULT '' COMMENT '商城邀请码',
  `shop_name` varchar(120) NOT NULL DEFAULT '在线商城' COMMENT '商城名称',
  `shop_notice` text COMMENT '商城公告',
  `template` tinyint(1) NOT NULL DEFAULT 1 COMMENT '模板1/2',
  `open_status` tinyint(1) NOT NULL DEFAULT 1 COMMENT '商城开关',
  `settle_mode` varchar(16) NOT NULL DEFAULT 'platform' COMMENT 'platform/merchant',
  `tx_account` varchar(128) DEFAULT NULL COMMENT '提现账号',
  `pay_api_url` varchar(255) DEFAULT NULL COMMENT '支付网关地址',
  `pay_pid` varchar(80) DEFAULT NULL COMMENT '支付PID',
  `pay_key` varchar(255) DEFAULT NULL COMMENT '支付KEY(建议加密)',
  `pay_methods` varchar(120) NOT NULL DEFAULT 'wxpay,alipay' COMMENT '支付方式',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_uid` (`uid`),
  UNIQUE KEY `uk_yqm` (`yqm`),
  KEY `idx_open_status` (`open_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='在线商城商户配置';

-- A2) 商城地址（支持多入口）
CREATE TABLE IF NOT EXISTS `qingka_wangke_shop_access` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `uid` int(11) NOT NULL COMMENT '商户UID',
  `access_code` varchar(64) NOT NULL COMMENT '访问码',
  `title` varchar(120) NOT NULL DEFAULT '' COMMENT '地址名称',
  `bind_domain` varchar(255) DEFAULT NULL COMMENT '绑定域名',
  `is_default` tinyint(1) NOT NULL DEFAULT 0 COMMENT '默认地址',
  `status` tinyint(1) NOT NULL DEFAULT 1 COMMENT '状态',
  `visit_count` int(11) NOT NULL DEFAULT 0 COMMENT '访问次数',
  `last_visit_at` datetime DEFAULT NULL COMMENT '最后访问时间',
  `expire_at` datetime DEFAULT NULL COMMENT '过期时间',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_access_code` (`access_code`),
  KEY `idx_uid_status` (`uid`,`status`),
  KEY `idx_uid_default` (`uid`,`is_default`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='在线商城地址';

-- A3) 商品覆盖（复刻 pear_shop_shangpin）
CREATE TABLE IF NOT EXISTS `qingka_wangke_shop_goods` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `uid` int(11) NOT NULL COMMENT '商户UID',
  `cid` int(11) NOT NULL COMMENT '商品CID',
  `fenlei` int(11) DEFAULT NULL COMMENT '分类ID',
  `title` varchar(255) NOT NULL DEFAULT '' COMMENT '展示标题',
  `price` decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '售价',
  `cost_price` decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '成本价快照',
  `sort` int(11) NOT NULL DEFAULT 100 COMMENT '排序',
  `status` tinyint(1) NOT NULL DEFAULT 1 COMMENT '1上架0下架',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_uid_cid` (`uid`,`cid`),
  KEY `idx_uid_status_sort` (`uid`,`status`,`sort`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='在线商城商品覆盖';

-- A4) 商城订单（复刻 pear_shop_order）
CREATE TABLE IF NOT EXISTS `qingka_wangke_shop_order` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `merchant_uid` int(11) NOT NULL COMMENT '商户UID',
  `access_id` bigint(20) DEFAULT NULL COMMENT '地址ID',
  `access_code` varchar(64) DEFAULT NULL COMMENT '访问码快照',
  `out_trade_no` varchar(64) NOT NULL COMMENT '商城订单号',
  `trade_no` varchar(100) DEFAULT NULL COMMENT '支付交易号',
  `pay_order_id` int(11) DEFAULT NULL COMMENT '关联 qingka_wangke_pay.oid',
  `pay_cfg_uid` int(11) DEFAULT NULL COMMENT '支付配置UID',
  `settle_mode` varchar(16) NOT NULL DEFAULT 'platform' COMMENT 'platform/merchant',
  `pay_type` varchar(20) DEFAULT NULL COMMENT '支付方式',
  `buyer_account` varchar(255) NOT NULL DEFAULT '' COMMENT '下单账号',
  `buyer_password` varchar(255) NOT NULL DEFAULT '' COMMENT '下单密码',
  `school` varchar(255) DEFAULT NULL COMMENT '学校',
  `cid` int(11) DEFAULT NULL COMMENT '商品CID',
  `course_name` varchar(255) DEFAULT NULL COMMENT '课程名',
  `course_count` int(11) NOT NULL DEFAULT 1 COMMENT '课程数',
  `pay_amount` decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '支付金额',
  `cost_amount` decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '成本',
  `final_income` decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '入账金额',
  `status` varchar(20) NOT NULL DEFAULT 'pending' COMMENT 'pending/paid/completed/failed/closed',
  `error_msg` varchar(255) DEFAULT NULL COMMENT '错误信息',
  `raw_payload` text COMMENT '原始参数JSON',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `pay_time` datetime DEFAULT NULL COMMENT '支付时间',
  `complete_time` datetime DEFAULT NULL COMMENT '完成时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_out_trade_no` (`out_trade_no`),
  KEY `idx_merchant_status_time` (`merchant_uid`,`status`,`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='在线商城订单';

-- A5) 商户钱包（复刻 pear_shop_qianbao）
CREATE TABLE IF NOT EXISTS `qingka_wangke_shop_wallet` (
  `uid` int(11) NOT NULL COMMENT '商户UID',
  `withdrawable` decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '可提现',
  `frozen` decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '冻结',
  `total_income` decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '累计收入',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`uid`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='在线商城钱包';

-- A6) 提现申请（复刻 pear_shop_tixan）
CREATE TABLE IF NOT EXISTS `qingka_wangke_shop_withdraw` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `uid` int(11) NOT NULL COMMENT '商户UID',
  `amount` decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '申请金额',
  `fee_rate` decimal(5,2) NOT NULL DEFAULT 0.00 COMMENT '费率%',
  `fee_amount` decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '手续费',
  `net_amount` decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '到账金额',
  `type` varchar(16) NOT NULL DEFAULT 'local' COMMENT 'local/alipay',
  `account` varchar(128) DEFAULT NULL COMMENT '提现账户',
  `status` tinyint(1) NOT NULL DEFAULT 0 COMMENT '0待审1通过2拒绝',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `operator_uid` int(11) DEFAULT NULL COMMENT '审核人UID',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `processed_at` datetime DEFAULT NULL COMMENT '审核时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_uid_status` (`uid`,`status`),
  KEY `idx_status_created` (`status`,`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='在线商城提现申请';

-- =====================================================
-- B. 扩展旧表字段（幂等）
-- =====================================================
SET @db_name := DATABASE();

-- order.shop_order_no
SET @col_exists := (
  SELECT COUNT(1) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA=@db_name AND TABLE_NAME='qingka_wangke_order' AND COLUMN_NAME='shop_order_no'
);
SET @sql := IF(@col_exists=0,
  'ALTER TABLE `qingka_wangke_order` ADD COLUMN `shop_order_no` varchar(64) DEFAULT NULL COMMENT ''商城订单号''',
  'SELECT ''skip order.shop_order_no'''
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- order.shop_source
SET @col_exists := (
  SELECT COUNT(1) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA=@db_name AND TABLE_NAME='qingka_wangke_order' AND COLUMN_NAME='shop_source'
);
SET @sql := IF(@col_exists=0,
  'ALTER TABLE `qingka_wangke_order` ADD COLUMN `shop_source` tinyint(1) NOT NULL DEFAULT 0 COMMENT ''订单来源 0普通 1商城''',
  'SELECT ''skip order.shop_source'''
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- order.shop_merchant_uid
SET @col_exists := (
  SELECT COUNT(1) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA=@db_name AND TABLE_NAME='qingka_wangke_order' AND COLUMN_NAME='shop_merchant_uid'
);
SET @sql := IF(@col_exists=0,
  'ALTER TABLE `qingka_wangke_order` ADD COLUMN `shop_merchant_uid` int(11) DEFAULT NULL COMMENT ''商城商户UID''',
  'SELECT ''skip order.shop_merchant_uid'''
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- order.shop_access_id
SET @col_exists := (
  SELECT COUNT(1) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA=@db_name AND TABLE_NAME='qingka_wangke_order' AND COLUMN_NAME='shop_access_id'
);
SET @sql := IF(@col_exists=0,
  'ALTER TABLE `qingka_wangke_order` ADD COLUMN `shop_access_id` bigint(20) DEFAULT NULL COMMENT ''商城地址ID''',
  'SELECT ''skip order.shop_access_id'''
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- order.shop_goods_id
SET @col_exists := (
  SELECT COUNT(1) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA=@db_name AND TABLE_NAME='qingka_wangke_order' AND COLUMN_NAME='shop_goods_id'
);
SET @sql := IF(@col_exists=0,
  'ALTER TABLE `qingka_wangke_order` ADD COLUMN `shop_goods_id` bigint(20) DEFAULT NULL COMMENT ''商城商品覆盖ID''',
  'SELECT ''skip order.shop_goods_id'''
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- pay.biz_type
SET @col_exists := (
  SELECT COUNT(1) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA=@db_name AND TABLE_NAME='qingka_wangke_pay' AND COLUMN_NAME='biz_type'
);
SET @sql := IF(@col_exists=0,
  'ALTER TABLE `qingka_wangke_pay` ADD COLUMN `biz_type` varchar(32) NOT NULL DEFAULT ''recharge'' COMMENT ''业务类型 recharge/shop''',
  'SELECT ''skip pay.biz_type'''
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- pay.biz_order_no
SET @col_exists := (
  SELECT COUNT(1) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA=@db_name AND TABLE_NAME='qingka_wangke_pay' AND COLUMN_NAME='biz_order_no'
);
SET @sql := IF(@col_exists=0,
  'ALTER TABLE `qingka_wangke_pay` ADD COLUMN `biz_order_no` varchar(64) DEFAULT NULL COMMENT ''业务订单号''',
  'SELECT ''skip pay.biz_order_no'''
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- pay.merchant_uid
SET @col_exists := (
  SELECT COUNT(1) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA=@db_name AND TABLE_NAME='qingka_wangke_pay' AND COLUMN_NAME='merchant_uid'
);
SET @sql := IF(@col_exists=0,
  'ALTER TABLE `qingka_wangke_pay` ADD COLUMN `merchant_uid` int(11) DEFAULT NULL COMMENT ''商城商户UID''',
  'SELECT ''skip pay.merchant_uid'''
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- pay.shop_access_id
SET @col_exists := (
  SELECT COUNT(1) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA=@db_name AND TABLE_NAME='qingka_wangke_pay' AND COLUMN_NAME='shop_access_id'
);
SET @sql := IF(@col_exists=0,
  'ALTER TABLE `qingka_wangke_pay` ADD COLUMN `shop_access_id` bigint(20) DEFAULT NULL COMMENT ''商城地址ID''',
  'SELECT ''skip pay.shop_access_id'''
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- pay.shop_goods_id
SET @col_exists := (
  SELECT COUNT(1) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA=@db_name AND TABLE_NAME='qingka_wangke_pay' AND COLUMN_NAME='shop_goods_id'
);
SET @sql := IF(@col_exists=0,
  'ALTER TABLE `qingka_wangke_pay` ADD COLUMN `shop_goods_id` bigint(20) DEFAULT NULL COMMENT ''商城商品覆盖ID''',
  'SELECT ''skip pay.shop_goods_id'''
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- pay.pay_cfg_uid
SET @col_exists := (
  SELECT COUNT(1) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA=@db_name AND TABLE_NAME='qingka_wangke_pay' AND COLUMN_NAME='pay_cfg_uid'
);
SET @sql := IF(@col_exists=0,
  'ALTER TABLE `qingka_wangke_pay` ADD COLUMN `pay_cfg_uid` int(11) DEFAULT NULL COMMENT ''支付配置UID''',
  'SELECT ''skip pay.pay_cfg_uid'''
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- pay.remarks
SET @col_exists := (
  SELECT COUNT(1) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA=@db_name AND TABLE_NAME='qingka_wangke_pay' AND COLUMN_NAME='remarks'
);
SET @sql := IF(@col_exists=0,
  'ALTER TABLE `qingka_wangke_pay` ADD COLUMN `remarks` varchar(255) DEFAULT NULL COMMENT ''备注''',
  'SELECT ''skip pay.remarks'''
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 常用索引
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

-- =====================================================
-- C. 配置默认值（只补缺失）
-- =====================================================
INSERT IGNORE INTO `qingka_wangke_config` (`v`, `k`) VALUES ('onlineStore_open', '1');
INSERT IGNORE INTO `qingka_wangke_config` (`v`, `k`) VALUES ('onlineStore_name', '在线商城');
INSERT IGNORE INTO `qingka_wangke_config` (`v`, `k`) VALUES ('onlineStore_notice', '欢迎使用在线商城');
INSERT IGNORE INTO `qingka_wangke_config` (`v`, `k`) VALUES ('onlineStore_add', '0');
INSERT IGNORE INTO `qingka_wangke_config` (`v`, `k`) VALUES ('onlineStore_trdltz', '1');
INSERT IGNORE INTO `qingka_wangke_config` (`v`, `k`) VALUES ('onlineStore_pay_methods', 'wxpay,alipay');
INSERT IGNORE INTO `qingka_wangke_config` (`v`, `k`) VALUES ('platform_pay_apiurl', '');
INSERT IGNORE INTO `qingka_wangke_config` (`v`, `k`) VALUES ('platform_pay_pid', '');
INSERT IGNORE INTO `qingka_wangke_config` (`v`, `k`) VALUES ('platform_pay_key', '');
INSERT IGNORE INTO `qingka_wangke_config` (`v`, `k`) VALUES ('platform_payment_methods', 'wxpay,alipay');
INSERT IGNORE INTO `qingka_wangke_config` (`v`, `k`) VALUES ('withdraw_fee_rate', '0');
INSERT IGNORE INTO `qingka_wangke_config` (`v`, `k`) VALUES ('withdraw_min_amount', '0');
INSERT IGNORE INTO `qingka_wangke_config` (`v`, `k`) VALUES ('withdraw_max_amount', '0');
INSERT IGNORE INTO `qingka_wangke_config` (`v`, `k`) VALUES ('withdraw_enabled', '1');
INSERT IGNORE INTO `qingka_wangke_config` (`v`, `k`) VALUES ('shop_unlock_min_balance', '10');

-- 初始化管理员默认商城配置
INSERT INTO `qingka_wangke_shop_shezhi`
(`uid`,`yqm`,`shop_name`,`shop_notice`,`template`,`open_status`,`settle_mode`,`pay_methods`,`created_at`,`updated_at`)
SELECT 1, 'admin-shop', '在线商城', '欢迎使用在线商城', 1, 1, 'platform', 'wxpay,alipay', NOW(), NOW()
FROM DUAL
WHERE EXISTS (SELECT 1 FROM `qingka_wangke_user` WHERE `uid`=1)
  AND NOT EXISTS (SELECT 1 FROM `qingka_wangke_shop_shezhi` WHERE `uid`=1);

-- =====================================================
-- D. 菜单修复（在线商城必须为一级目录 /zxcz）
-- =====================================================
SET @xtgl_id := (
  SELECT id FROM qingka_wangke_menus
  WHERE path = '/xtgl' AND type = 'catalog'
  ORDER BY id ASC LIMIT 1
);
SET @zjgl_id := (
  SELECT id FROM qingka_wangke_menus
  WHERE pid = @xtgl_id AND path = 'zjgl'
  ORDER BY id ASC LIMIT 1
);
SET @wkgl_id := (
  SELECT id FROM qingka_wangke_menus
  WHERE path = '/wkgl' AND type = 'catalog'
  ORDER BY id ASC LIMIT 1
);

-- 清理旧：网课管理下 zxsc
DELETE r
FROM qingka_wangke_role_menu_auth r
JOIN qingka_wangke_menus m ON m.id = r.menu_id
WHERE m.pid = @wkgl_id AND m.path = 'zxsc' AND m.type = 'menu';

DELETE FROM qingka_wangke_menus
WHERE pid = @wkgl_id AND path = 'zxsc' AND type = 'menu';

-- 确保 /zxcz 存在于一级
INSERT INTO qingka_wangke_menus
(pid, name, type, path, component, redirect, auth_code, status, sort, meta, permission_mode, created_at, updated_at)
SELECT
  0, 'Zxcz', 'catalog', '/zxcz', '/index/index', NULL, 'Zxcz', 1, 4,
  '{"icon":"ri:store-2-line","title":"在线商城","keepAlive":false,"isHide":false,"isEnable":true}',
  'none', NOW(), NOW()
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1 FROM qingka_wangke_menus WHERE pid = 0 AND path = '/zxcz' AND type = 'catalog'
);

SET @zxcz_catalog_id := (
  SELECT id FROM qingka_wangke_menus
  WHERE pid = 0 AND path = '/zxcz' AND type = 'catalog'
  ORDER BY id ASC LIMIT 1
);

UPDATE qingka_wangke_menus
SET name='Zxcz',
    component='/index/index',
    auth_code='Zxcz',
    status=1,
    sort=4,
    meta='{"icon":"ri:store-2-line","title":"在线商城","keepAlive":false,"isHide":false,"isEnable":true}',
    permission_mode='none',
    updated_at=NOW()
WHERE id=@zxcz_catalog_id;

-- /zxcz 下三个标准子菜单
INSERT INTO qingka_wangke_menus
(pid, name, type, path, component, redirect, auth_code, status, sort, meta, permission_mode, created_at, updated_at)
SELECT @zxcz_catalog_id, 'Zxsc', 'menu', 'zxsc', '/zxcz/zxsc', NULL, 'Zxsc', 1, 1,
       '{"icon":"ri:store-line","title":"在线商城","keepAlive":false,"isHide":false,"isEnable":true}',
       'none', NOW(), NOW()
FROM DUAL
WHERE @zxcz_catalog_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM qingka_wangke_menus WHERE pid=@zxcz_catalog_id AND path='zxsc' AND type='menu');

INSERT INTO qingka_wangke_menus
(pid, name, type, path, component, redirect, auth_code, status, sort, meta, permission_mode, created_at, updated_at)
SELECT @zxcz_catalog_id, 'Spfl', 'menu', 'spfl', '/zxcz/spfl', NULL, 'Spfl', 1, 2,
       '{"icon":"ri:list-check-2","title":"商品分类","keepAlive":false,"isHide":false,"isEnable":true}',
       'none', NOW(), NOW()
FROM DUAL
WHERE @zxcz_catalog_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM qingka_wangke_menus WHERE pid=@zxcz_catalog_id AND path='spfl' AND type='menu');

INSERT INTO qingka_wangke_menus
(pid, name, type, path, component, redirect, auth_code, status, sort, meta, permission_mode, created_at, updated_at)
SELECT @zxcz_catalog_id, 'Scjl', 'menu', 'scjl', '/zxcz/scjl', NULL, 'Scjl', 1, 3,
       '{"icon":"ri:file-list-3-line","title":"商城记录","keepAlive":false,"isHide":false,"isEnable":true}',
       'none', NOW(), NOW()
FROM DUAL
WHERE @zxcz_catalog_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM qingka_wangke_menus WHERE pid=@zxcz_catalog_id AND path='scjl' AND type='menu');

-- 资金管理下新增 提现审核
INSERT INTO qingka_wangke_menus
(pid, name, type, path, component, redirect, auth_code, status, sort, meta, permission_mode, created_at, updated_at)
SELECT @zjgl_id, 'Txsh', 'menu', 'txsh', '/xtgl/zjgl/txsh', NULL, 'Txsh', 1, 4,
       '{"icon":"ri:bank-card-line","title":"提现审核","keepAlive":false,"isHide":false,"isEnable":true}',
       'none', NOW(), NOW()
FROM DUAL
WHERE @zjgl_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM qingka_wangke_menus WHERE pid=@zjgl_id AND path='txsh' AND type='menu');

SET @menu_zxcz := (SELECT id FROM qingka_wangke_menus WHERE pid=0 AND path='/zxcz' AND type='catalog' ORDER BY id ASC LIMIT 1);
SET @menu_zxsc := (SELECT id FROM qingka_wangke_menus WHERE pid=@menu_zxcz AND path='zxsc' AND type='menu' ORDER BY id ASC LIMIT 1);
SET @menu_spfl := (SELECT id FROM qingka_wangke_menus WHERE pid=@menu_zxcz AND path='spfl' AND type='menu' ORDER BY id ASC LIMIT 1);
SET @menu_scjl := (SELECT id FROM qingka_wangke_menus WHERE pid=@menu_zxcz AND path='scjl' AND type='menu' ORDER BY id ASC LIMIT 1);
SET @menu_txsh := (SELECT id FROM qingka_wangke_menus WHERE pid=@zjgl_id AND path='txsh' AND type='menu' ORDER BY id ASC LIMIT 1);

-- 角色授权（R_SUPER=34, R_ADMIN=35）
INSERT IGNORE INTO qingka_wangke_role_menu_auth
(role_id, menu_id, grant_type, auth_mark, grant_value, status, created_at, updated_at)
SELECT 34, @menu_zxcz, 'menu', 'visible', '', 1, NOW(), NOW() FROM DUAL WHERE @menu_zxcz IS NOT NULL;
INSERT IGNORE INTO qingka_wangke_role_menu_auth
(role_id, menu_id, grant_type, auth_mark, grant_value, status, created_at, updated_at)
SELECT 34, @menu_zxsc, 'menu', 'visible', '', 1, NOW(), NOW() FROM DUAL WHERE @menu_zxsc IS NOT NULL;
INSERT IGNORE INTO qingka_wangke_role_menu_auth
(role_id, menu_id, grant_type, auth_mark, grant_value, status, created_at, updated_at)
SELECT 34, @menu_spfl, 'menu', 'visible', '', 1, NOW(), NOW() FROM DUAL WHERE @menu_spfl IS NOT NULL;
INSERT IGNORE INTO qingka_wangke_role_menu_auth
(role_id, menu_id, grant_type, auth_mark, grant_value, status, created_at, updated_at)
SELECT 34, @menu_scjl, 'menu', 'visible', '', 1, NOW(), NOW() FROM DUAL WHERE @menu_scjl IS NOT NULL;
INSERT IGNORE INTO qingka_wangke_role_menu_auth
(role_id, menu_id, grant_type, auth_mark, grant_value, status, created_at, updated_at)
SELECT 34, @menu_txsh, 'menu', 'visible', '', 1, NOW(), NOW() FROM DUAL WHERE @menu_txsh IS NOT NULL;

INSERT IGNORE INTO qingka_wangke_role_menu_auth
(role_id, menu_id, grant_type, auth_mark, grant_value, status, created_at, updated_at)
SELECT 35, @menu_zxcz, 'menu', 'visible', '', 1, NOW(), NOW() FROM DUAL WHERE @menu_zxcz IS NOT NULL;
INSERT IGNORE INTO qingka_wangke_role_menu_auth
(role_id, menu_id, grant_type, auth_mark, grant_value, status, created_at, updated_at)
SELECT 35, @menu_zxsc, 'menu', 'visible', '', 1, NOW(), NOW() FROM DUAL WHERE @menu_zxsc IS NOT NULL;
INSERT IGNORE INTO qingka_wangke_role_menu_auth
(role_id, menu_id, grant_type, auth_mark, grant_value, status, created_at, updated_at)
SELECT 35, @menu_spfl, 'menu', 'visible', '', 1, NOW(), NOW() FROM DUAL WHERE @menu_spfl IS NOT NULL;
INSERT IGNORE INTO qingka_wangke_role_menu_auth
(role_id, menu_id, grant_type, auth_mark, grant_value, status, created_at, updated_at)
SELECT 35, @menu_scjl, 'menu', 'visible', '', 1, NOW(), NOW() FROM DUAL WHERE @menu_scjl IS NOT NULL;
INSERT IGNORE INTO qingka_wangke_role_menu_auth
(role_id, menu_id, grant_type, auth_mark, grant_value, status, created_at, updated_at)
SELECT 35, @menu_txsh, 'menu', 'visible', '', 1, NOW(), NOW() FROM DUAL WHERE @menu_txsh IS NOT NULL;

SET FOREIGN_KEY_CHECKS = 1;
