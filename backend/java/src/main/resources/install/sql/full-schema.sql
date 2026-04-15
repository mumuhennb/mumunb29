/*
 Navicat Premium Dump SQL

 Source Server         : 2969925
 Source Server Type    : MySQL
 Source Server Version : 50726 (5.7.26)
 Source Host           : localhost:3306
 Source Schema         : 2969925

 Target Server Type    : MySQL
 Target Server Version : 50726 (5.7.26)
 File Encoding         : 65001

 Date: 17/03/2026 23:16:36
*/

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------
-- Table structure for qingka_baitan
-- ----------------------------
DROP TABLE IF EXISTS `qingka_baitan`;
CREATE TABLE `qingka_baitan`  (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `type` varchar(2) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  `userName` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  `nikeName` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  `sid` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  `endDate` datetime NULL DEFAULT NULL,
  `status` varchar(2) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  `uid` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  `passWord` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  `createTime` datetime NULL DEFAULT NULL,
  `week` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  `report` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_userName`(`userName`) USING BTREE,
  INDEX `idx_passWord`(`passWord`) USING BTREE,
  INDEX `idx_type`(`type`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_class
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_class`;
CREATE TABLE `qingka_wangke_class`  (
  `cid` int(11) NOT NULL AUTO_INCREMENT,
  `sort` int(50) NULL DEFAULT NULL,
  `name` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `queryplat` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `getnoun` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `docking` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `noun` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `price` decimal(10, 2) NOT NULL DEFAULT 0.00,
  `yunsuan` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT '*',
  `content` varchar(1000) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `addtime` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `status` int(11) NULL DEFAULT 1,
  `fenlei` varchar(11) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `nocheck` int(11) NULL DEFAULT 0,
  `gaimi` tinyint(1) NOT NULL DEFAULT 0,
  `zanting` tinyint(1) NOT NULL DEFAULT 0,
  `rizhi` tinyint(1) NOT NULL DEFAULT 0,
  `fankui` tinyint(1) NOT NULL DEFAULT 0,
  `youxian` tinyint(1) NOT NULL DEFAULT 0,
  `qiehuanxiangmu` tinyint(1) NOT NULL DEFAULT 0,
  `zdyfskg` tinyint(1) NOT NULL DEFAULT 0,
  `zdysckg` tinyint(1) NOT NULL DEFAULT 0,
  `kjxxkg` tinyint(1) NOT NULL DEFAULT 0,
  `zhsrzkg` tinyint(1) NOT NULL DEFAULT 0,
  `kechengzhuanhuankg` tinyint(1) NOT NULL DEFAULT 0,
  `shichangxiugaikg` tinyint(1) NOT NULL DEFAULT 0,
  `zhouqixiugaikg` tinyint(1) NOT NULL DEFAULT 0,
  `yjyxuexijilukg` tinyint(1) NOT NULL DEFAULT 0,
  `shoudongjiaojuankg` tinyint(1) NOT NULL DEFAULT 0,
  `anquanmoshikg` tinyint(1) NOT NULL DEFAULT 0,
  PRIMARY KEY (`cid`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 5893 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_class_config
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_class_config`;
CREATE TABLE `qingka_wangke_class_config`  (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `hyid` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL,
  `huoyuan_price_rate` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL,
  `huoyuan_category_price` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL,
  `huoyuan_price_add` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL,
  `huoyuan_category_add` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL,
  `huoyuan_category_bind` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL,
  `skip_rule` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL,
  `replace_rule` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL,
  `klsjkg` tinyint(1) NULL DEFAULT 0,
  `huoyuan_klsj_map` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL,
  `huoyuan_balance_watch_map` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL,
  `huoyuan_balance_threshold_map` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL,
  `qzkg` tinyint(1) NULL DEFAULT 1,
  `tgkg` tinyint(1) NULL DEFAULT 1,
  `flyskg` tinyint(1) NOT NULL DEFAULT 0,
  `price_mode` tinyint(1) NOT NULL DEFAULT 0,
  `auto_map_min_samples` int(11) NOT NULL DEFAULT 8,
  `auto_map_min_ratio` decimal(3, 2) NOT NULL DEFAULT 0.60,
  `add_prefix_enabled` tinyint(1) NOT NULL DEFAULT 0,
  `add_prefix_by_category` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL,
  `tbms` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT 'full',
  `ltxgjg` int(11) NULL DEFAULT 300,
  `tskg` tinyint(1) NULL DEFAULT 1,
  `sdurl` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL,
  `zmsjkg` tinyint(1) NULL DEFAULT 0,
  `tbjgkg` tinyint(1) NULL DEFAULT 1,
  `tbsmkg` tinyint(1) NULL DEFAULT 1,
  `tbsjmc` tinyint(1) NULL DEFAULT 0,
  `tbztkg` tinyint(1) NULL DEFAULT 1,
  `qzdqjg` tinyint(1) NULL DEFAULT 0,
  `remark` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL,
  `created_at` datetime NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 3 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_class_log
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_class_log`;
CREATE TABLE `qingka_wangke_class_log`  (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `product_id` int(11) NULL DEFAULT 0,
  `huoyuan_id` int(11) NULL DEFAULT 0,
  `huoyuan_name` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT '',
  `platform_name` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT '',
  `fenlei_id` int(11) NULL DEFAULT 0,
  `fenlei_name` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT '',
  `action` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT '',
  `data_before` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL,
  `data_after` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL,
  `operator` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT '',
  `op_time` datetime NULL DEFAULT NULL,
  `remark` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL,
  `push_status` tinyint(1) NULL DEFAULT 0,
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_op_time`(`op_time`) USING BTREE,
  INDEX `idx_action`(`action`) USING BTREE,
  INDEX `idx_product`(`product_id`) USING BTREE,
  INDEX `idx_huoyuan`(`huoyuan_id`) USING BTREE,
  INDEX `idx_operator`(`operator`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 3337 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_config
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_config`;
CREATE TABLE `qingka_wangke_config`  (
  `v` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL,
  `k` text CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL,
  PRIMARY KEY (`v`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_dengji
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_dengji`;
CREATE TABLE `qingka_wangke_dengji`  (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `sort` int(11) NULL DEFAULT 0,
  `name` varchar(11) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `rate` decimal(10, 2) NULL DEFAULT NULL,
  `money` decimal(10, 2) NULL DEFAULT NULL,
  `addkf` varchar(11) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `gjkf` varchar(11) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `status` varchar(11) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `time` varchar(11) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `czAuth` varchar(11) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '0',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 10 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_emails
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_emails`;
CREATE TABLE `qingka_wangke_emails`  (
  `eid` int(11) NOT NULL AUTO_INCREMENT,
  `uid` int(11) NULL DEFAULT NULL,
  `status` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '0',
  `f` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL,
  `f_t` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL,
  `f_c` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL,
  `j` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL,
  `type` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL,
  `addtime` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL,
  `endtime` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL,
  `cpid` int(11) NULL DEFAULT NULL,
  `status_t` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL,
  PRIMARY KEY (`eid`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 36 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_fenlei
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_fenlei`;
CREATE TABLE `qingka_wangke_fenlei`  (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `sort` int(11) NULL DEFAULT NULL,
  `top_sort` int(11) NOT NULL DEFAULT 0,
  `name` varchar(11) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `status` varchar(11) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `tjxm` tinyint(1) NOT NULL DEFAULT 0,
  `tj_expires_at` datetime NULL DEFAULT NULL,
  `tags_json` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL,
  `time` varchar(11) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 25 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_gongdan
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_gongdan`;
CREATE TABLE `qingka_wangke_gongdan`  (
  `gid` int(11) NOT NULL AUTO_INCREMENT,
  `uid` int(3) NULL DEFAULT NULL,
  `assignee` int(11) NULL DEFAULT NULL,
  `region` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `priority` enum('low','normal','high','urgent') CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT 'normal',
  `title` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `content` varchar(6666) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `state` varchar(11) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `addtime` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `created_at` datetime NULL DEFAULT NULL,
  `updated_at` datetime NULL DEFAULT NULL,
  `last_message_at` datetime NULL DEFAULT NULL,
  `last_message_from` enum('user','agent','system') CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  `last_snippet` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  `closed_at` datetime NULL DEFAULT NULL,
  `close_reason` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  `unread_user` int(11) NOT NULL DEFAULT 0,
  `unread_agent` int(11) NOT NULL DEFAULT 0,
  `last_read_user_at` datetime NULL DEFAULT NULL,
  `last_read_agent_at` datetime NULL DEFAULT NULL,
  `version` int(11) NOT NULL DEFAULT 0,
  `oid` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL,
  `tags` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  `chat` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL,
  `images` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL,
  PRIMARY KEY (`gid`) USING BTREE,
  INDEX `idx_state`(`state`) USING BTREE,
  INDEX `idx_region`(`region`) USING BTREE,
  INDEX `idx_uid`(`uid`) USING BTREE,
  INDEX `idx_assignee`(`assignee`) USING BTREE,
  INDEX `idx_addtime`(`addtime`) USING BTREE,
  INDEX `idx_last_message_at`(`last_message_at`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 55 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_gonggao
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_gonggao`;
CREATE TABLE `qingka_wangke_gonggao`  (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `title` text CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL,
  `content` text CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL,
  `time` text CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL,
  `uid` int(11) NOT NULL,
  `status` varchar(11) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL,
  `zhiding` varchar(11) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL,
  `author` varchar(255) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL,
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 6 CHARACTER SET = utf8 COLLATE = utf8_general_ci ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_help
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_help`;
CREATE TABLE `qingka_wangke_help`  (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `title` varchar(500) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `content` varchar(6666) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `addTime` varchar(100) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `upTime` varchar(100) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `ip` varchar(50) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `sort` varchar(9000) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `status` varchar(10) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `readUIDS` varchar(4000) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 6 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_homenotice
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_homenotice`;
CREATE TABLE `qingka_wangke_homenotice`  (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `sort` int(50) NULL DEFAULT 10,
  `status` varchar(20) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `title` varchar(250) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL,
  `author` varchar(100) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `top` varchar(10) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `addtime` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `uptime` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `readUIDS` varchar(4000) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 18 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_huodong
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_huodong`;
CREATE TABLE `qingka_wangke_huodong`  (
  `id` bigint(20) UNSIGNED NOT NULL AUTO_INCREMENT,
  `uid` int(11) NOT NULL DEFAULT 0,
  `hid` int(11) NOT NULL DEFAULT 0,
  `reward` decimal(18, 2) NOT NULL DEFAULT 0.00,
  `addtime` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_uid_hid`(`uid`, `hid`) USING BTREE,
  INDEX `idx_hid`(`hid`) USING BTREE,
  INDEX `idx_uid_time`(`uid`, `addtime`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 3 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_huodongpz
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_huodongpz`;
CREATE TABLE `qingka_wangke_huodongpz`  (
  `hid` int(11) NOT NULL AUTO_INCREMENT,
  `title` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '',
  `type` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '',
  `content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL,
  `require_value` decimal(18, 2) NOT NULL DEFAULT 0.00,
  `reward` decimal(18, 2) NOT NULL DEFAULT 0.00,
  `start_time` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL,
  `end_time` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL,
  `status` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '1',
  `sort` int(11) NOT NULL DEFAULT 0,
  `addtime` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL,
  `endtime` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL,
  PRIMARY KEY (`hid`) USING BTREE,
  INDEX `idx_status_sort`(`status`, `sort`) USING BTREE,
  INDEX `idx_type`(`type`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 4 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_huoyuan
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_huoyuan`;
CREATE TABLE `qingka_wangke_huoyuan`  (
  `hid` int(11) NOT NULL AUTO_INCREMENT,
  `pt` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `biz_category` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT 'wangke',
  `name` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `url` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `user` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `pass` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `token` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `ip` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `cookie` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `money` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `moneyyz` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `status` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT '0',
  `addtime` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `endtime` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `rzfs` tinyint(1) NOT NULL DEFAULT 1,
  `gonggong_cs` json NULL,
  `gonggong_tou` json NULL,
  `chake_kg` tinyint(1) NOT NULL DEFAULT 1,
  `chake_pz` json NULL,
  `xiadan_kg` tinyint(1) NOT NULL DEFAULT 1,
  `xiadan_pz` json NULL,
  `jindu_kg` tinyint(1) NOT NULL DEFAULT 1,
  `jindu_pz` json NULL,
  `bushua_kg` tinyint(1) NOT NULL DEFAULT 1,
  `bushua_pz` json NULL,
  `gaimi_kg` tinyint(1) NOT NULL DEFAULT 0,
  `gaimi_pz` json NULL,
  `zanting_kg` tinyint(1) NOT NULL DEFAULT 0,
  `zanting_pz` json NULL,
  `rizhi_kg` tinyint(1) NOT NULL DEFAULT 0,
  `rizhi_pz` json NULL,
  `fankui_kg` tinyint(1) NOT NULL DEFAULT 0,
  `fankui_pz` json NULL,
  `yue_kg` tinyint(1) NOT NULL DEFAULT 0,
  `yue_pz` json NULL,
  `youxian_kg` tinyint(1) NOT NULL DEFAULT 0,
  `youxian_pz` json NULL,
  `qiehuanxiangmu_kg` tinyint(1) NOT NULL DEFAULT 0,
  `qiehuanxiangmu_pz` json NULL,
  `goods_pz` json NULL,
  `zt` tinyint(1) NOT NULL DEFAULT 1,
  `beizhu` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  PRIMARY KEY (`hid`) USING BTREE,
  INDEX `idx_huoyuan_pt_status`(`pt`, `status`) USING BTREE,
  INDEX `idx_huoyuan_biz_category`(`biz_category`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 9042 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_kami
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_kami`;
CREATE TABLE `qingka_wangke_kami`  (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `codeKey` text CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL,
  `code` varchar(250) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `price` varchar(6000) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `status` varchar(50) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `user` varchar(250) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `user_uid` varchar(250) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `usetime` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `addtime` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `uptime` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `onlynum` varchar(6000) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL,
  `endtime` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1196 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_log
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_log`;
CREATE TABLE `qingka_wangke_log`  (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `uid` int(11) NULL DEFAULT NULL,
  `type` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `text` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `money` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `smoney` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `ip` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `city` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL DEFAULT '',
  `address` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL DEFAULT '',
  `addtime` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_ip`(`ip`) USING BTREE,
  INDEX `idx_city`(`city`) USING BTREE,
  INDEX `idx_address`(`address`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 579158 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_login_log
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_login_log`;
CREATE TABLE `qingka_wangke_login_log`  (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `uid` int(11) NOT NULL DEFAULT 0,
  `user` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT '',
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT '0',
  `ip` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT '',
  `message` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT '',
  `addtime` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT '',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_uid`(`uid`) USING BTREE,
  INDEX `idx_user`(`user`) USING BTREE,
  INDEX `idx_addtime`(`addtime`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 345 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_menus
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_menus`;
CREATE TABLE `qingka_wangke_menus`  (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `pid` int(11) NOT NULL DEFAULT 0,
  `name` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT '',
  `type` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'menu',
  `path` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT '',
  `component` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  `redirect` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  `auth_code` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  `status` int(11) NOT NULL DEFAULT 1,
  `sort` int(11) NOT NULL DEFAULT 0,
  `meta` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL,
  `permission_mode` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'custom',
  `created_at` datetime NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_pid`(`pid`) USING BTREE,
  INDEX `idx_status`(`status`) USING BTREE,
  INDEX `idx_sort`(`sort`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 161 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_mijia
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_mijia`;
CREATE TABLE `qingka_wangke_mijia`  (
  `mid` int(11) NOT NULL AUTO_INCREMENT,
  `uid` int(11) NULL DEFAULT NULL,
  `cid` int(11) NULL DEFAULT NULL,
  `mode` tinyint(2) NOT NULL DEFAULT 0,
  `price` decimal(18, 6) NOT NULL DEFAULT 0.000000,
  `addtime` datetime NULL DEFAULT NULL,
  `uptime` datetime NULL DEFAULT NULL,
  PRIMARY KEY (`mid`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_order
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_order`;
CREATE TABLE `qingka_wangke_order`  (
  `oid` int(11) NOT NULL AUTO_INCREMENT,
  `uid` int(11) NOT NULL,
  `cid` int(11) NOT NULL,
  `fenlei` int(11) NOT NULL,
  `hid` int(11) NOT NULL,
  `yid` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL,
  `noun` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL,
  `ptname` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL,
  `school` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL,
  `name` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL,
  `user` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL,
  `pass` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL,
  `phone` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL,
  `kcname` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL,
  `kcid` text CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL,
  `status` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL DEFAULT '0',
  `dockstatus` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL DEFAULT '0',
  `process` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL,
  `remarks` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL,
  `jindutiao` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL,
  `fees` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL,
  `addtime` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL,
  `uptime` varchar(225) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL,
  `bsnum` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL DEFAULT '0',
  `bstime` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL DEFAULT '',
  `shichang` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL,
  `score` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL,
  `xiuxi` int(11) NOT NULL DEFAULT 0,
  `ip` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL,
  `courseStartTime` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL,
  `courseEndTime` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL,
  `examStartTime` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL,
  `chapterCount` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL,
  `unfinishedChapterCount` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL,
  `cookie` text CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL,
  `examEndTime` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL,
  `dlip` text CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL,
  `dakatime` text CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL,
  `leixing` varchar(11) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL,
  `docknum` int(1) NULL DEFAULT 0,
  `jiaojuan` varchar(10) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `anquan` varchar(10) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `wuchake` varchar(225) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL,
  `pushEmail` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT '',
  `pushEmailStatus` varchar(50) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT '0',
  `showdoc_push_url` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT '',
  `pushShowdocStatus` varchar(50) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT '0',
  `shop_order_no` varchar(64) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `shop_source` tinyint(1) NOT NULL DEFAULT 0,
  `shop_merchant_uid` int(11) NULL DEFAULT NULL,
  `shop_access_id` bigint(20) NULL DEFAULT NULL,
  `shop_goods_id` bigint(20) NULL DEFAULT NULL,
  PRIMARY KEY (`oid`) USING BTREE,
  INDEX `uid`(`uid`) USING BTREE,
  INDEX `cid`(`cid`) USING BTREE,
  INDEX `hid`(`hid`) USING BTREE,
  INDEX `yid`(`yid`) USING BTREE,
  INDEX `school`(`school`) USING BTREE,
  INDEX `user`(`user`) USING BTREE,
  INDEX `pass`(`pass`) USING BTREE,
  INDEX `status`(`status`) USING BTREE,
  INDEX `kcname`(`kcname`) USING BTREE,
  INDEX `idx_dockstatus_oid`(`dockstatus`, `oid`) USING BTREE,
  INDEX `idx_dockstatus_status_oid`(`dockstatus`, `status`, `oid`) USING BTREE,
  INDEX `idx_uid_addtime`(`uid`, `addtime`) USING BTREE,
  INDEX `idx_status`(`status`) USING BTREE,
  INDEX `idx_shop_order_no`(`shop_order_no`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 264194 CHARACTER SET = utf8 COLLATE = utf8_unicode_ci ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_pay
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_pay`;
CREATE TABLE `qingka_wangke_pay`  (
  `oid` int(11) NOT NULL AUTO_INCREMENT,
  `out_trade_no` varchar(64) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `trade_no` varchar(100) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `type` varchar(20) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `uid` int(11) NULL DEFAULT NULL,
  `num` int(11) NULL DEFAULT 1,
  `addtime` datetime NULL DEFAULT NULL,
  `endtime` datetime NULL DEFAULT NULL,
  `name` varchar(64) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `money` varchar(32) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `ip` varchar(20) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `domain` varchar(64) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `status` int(11) NULL DEFAULT NULL,
  `money2` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL,
  `payUser` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL,
  `biz_type` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'recharge',
  `biz_order_no` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  `merchant_uid` int(11) NULL DEFAULT NULL,
  `shop_access_id` bigint(20) NULL DEFAULT NULL,
  `shop_goods_id` bigint(20) NULL DEFAULT NULL,
  `pay_cfg_uid` int(11) NULL DEFAULT NULL,
  `remarks` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  PRIMARY KEY (`oid`) USING BTREE,
  INDEX `idx_pay_biz_type`(`biz_type`) USING BTREE,
  INDEX `idx_pay_biz_order_no`(`biz_order_no`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1403 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_push_logs
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_push_logs`;
CREATE TABLE `qingka_wangke_push_logs`  (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `order_id` int(11) NULL DEFAULT NULL,
  `uid` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  `type` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  `receiver_email` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  `receiver_uid` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  `showdoc_url` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  `content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL,
  `status` enum('success','failed') CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  `created_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 354 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_role
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_role`;
CREATE TABLE `qingka_wangke_role`  (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `role_key` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL,
  `role_name` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT '',
  `description` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT '',
  `status` int(11) NOT NULL DEFAULT 1,
  `enabled` tinyint(1) NOT NULL DEFAULT 1,
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `create_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'system',
  `update_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'system',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_role_key`(`role_key`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 37 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_role_menu_auth
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_role_menu_auth`;
CREATE TABLE `qingka_wangke_role_menu_auth`  (
  `role_id` int(11) NOT NULL,
  `menu_id` int(11) NOT NULL,
  `grant_type` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'button',
  `auth_mark` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL,
  `grant_value` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  `status` tinyint(1) NOT NULL DEFAULT 1,
  `created_at` datetime NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`role_id`, `menu_id`, `grant_type`, `auth_mark`) USING BTREE,
  UNIQUE INDEX `uk_role_menu_grant`(`role_id`, `menu_id`, `grant_type`, `auth_mark`) USING BTREE,
  INDEX `idx_role_id`(`role_id`) USING BTREE,
  INDEX `idx_menu_auth`(`menu_id`, `auth_mark`) USING BTREE,
  INDEX `idx_role_type_menu`(`role_id`, `grant_type`, `menu_id`, `status`) USING BTREE,
  INDEX `idx_menu_type`(`menu_id`, `grant_type`, `status`) USING BTREE,
  INDEX `idx_menu_id`(`menu_id`) USING BTREE,
  INDEX `idx_grant_type`(`grant_type`) USING BTREE,
  INDEX `idx_status`(`status`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_rw_pz
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_rw_pz`;
CREATE TABLE `qingka_wangke_rw_pz`  (
  `id` bigint(20) UNSIGNED NOT NULL AUTO_INCREMENT,
  `rwbm` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL,
  `rwmc` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL,
  `rwlx` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL,
  `sfkq` tinyint(1) NOT NULL DEFAULT 1,
  `zxzq` int(11) NOT NULL DEFAULT 60,
  `plsl` int(11) NOT NULL DEFAULT 200,
  `zdcs` int(11) NOT NULL DEFAULT 5,
  `px` int(11) NOT NULL DEFAULT 0,
  `kzcs` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL,
  `cjr` int(11) NULL DEFAULT NULL,
  `gxr` int(11) NULL DEFAULT NULL,
  `cjsj` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `gxsj` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_rwbm`(`rwbm`) USING BTREE,
  INDEX `idx_rwlx`(`rwlx`) USING BTREE,
  INDEX `idx_sfkq`(`sfkq`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1005118 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_rw_rz
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_rw_rz`;
CREATE TABLE `qingka_wangke_rw_rz`  (
  `id` bigint(20) UNSIGNED NOT NULL AUTO_INCREMENT,
  `rwbm` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL,
  `rwmc` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL,
  `rwlx` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL,
  `zt` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'success',
  `clsl` int(11) NOT NULL DEFAULT 0,
  `cgsl` int(11) NOT NULL DEFAULT 0,
  `sbsl` int(11) NOT NULL DEFAULT 0,
  `hsms` bigint(20) NOT NULL DEFAULT 0,
  `zxxx` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT '',
  `tjdl` int(11) NOT NULL DEFAULT 0,
  `tbdl` int(11) NOT NULL DEFAULT 0,
  `pldl` int(11) NOT NULL DEFAULT 0,
  `cfsj` datetime NOT NULL,
  `jssj` datetime NULL DEFAULT NULL,
  `cflx` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'auto',
  `cjr` int(11) NULL DEFAULT NULL,
  `cjsj` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_rwbm_cfsj`(`rwbm`, `cfsj`) USING BTREE,
  INDEX `idx_rwlx_cfsj`(`rwlx`, `cfsj`) USING BTREE,
  INDEX `idx_zt_cfsj`(`zt`, `cfsj`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 256794 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_rw_rzmx
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_rw_rzmx`;
CREATE TABLE `qingka_wangke_rw_rzmx`  (
  `id` bigint(20) UNSIGNED NOT NULL AUTO_INCREMENT,
  `rzid` bigint(20) UNSIGNED NOT NULL,
  `rwbm` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL,
  `ddid` int(11) NULL DEFAULT NULL,
  `mxzt` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL,
  `mxlx` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'other',
  `nr` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL,
  `status` tinyint(1) NOT NULL DEFAULT 0,
  `order_status` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT '',
  `order_process` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT '',
  `order_remarks` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL,
  `xqjson` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL,
  `cjsj` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_rzid_mxzt`(`rzid`, `mxzt`) USING BTREE,
  INDEX `idx_rzid_mxlx`(`rzid`, `mxlx`) USING BTREE,
  INDEX `idx_rzid_status`(`rzid`, `status`) USING BTREE,
  INDEX `idx_ddid`(`ddid`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 474004 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_shop_access
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_shop_access`;
CREATE TABLE `qingka_wangke_shop_access`  (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `uid` int(11) NOT NULL,
  `access_code` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL,
  `title` varchar(120) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT '',
  `bind_domain` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  `is_default` tinyint(1) NOT NULL DEFAULT 0,
  `status` tinyint(1) NOT NULL DEFAULT 1,
  `visit_count` int(11) NOT NULL DEFAULT 0,
  `last_visit_at` datetime NULL DEFAULT NULL,
  `expire_at` datetime NULL DEFAULT NULL,
  `remark` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_access_code`(`access_code`) USING BTREE,
  INDEX `idx_uid_status`(`uid`, `status`) USING BTREE,
  INDEX `idx_uid_default`(`uid`, `is_default`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for qingka_wangke_shop_goods
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_shop_goods`;
CREATE TABLE `qingka_wangke_shop_goods`  (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `uid` int(11) NOT NULL,
  `cid` int(11) NOT NULL,
  `fenlei` int(11) NULL DEFAULT NULL,
  `title` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT '',
  `price` decimal(10, 2) NOT NULL DEFAULT 0.00,
  `cost_price` decimal(10, 2) NOT NULL DEFAULT 0.00,
  `sort` int(11) NOT NULL DEFAULT 100,
  `status` tinyint(1) NOT NULL DEFAULT 1,
  `remark` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_uid_cid`(`uid`, `cid`) USING BTREE,
  INDEX `idx_uid_status_sort`(`uid`, `status`, `sort`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 289 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for qingka_wangke_shop_order
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_shop_order`;
CREATE TABLE `qingka_wangke_shop_order`  (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `merchant_uid` int(11) NOT NULL,
  `access_id` bigint(20) NULL DEFAULT NULL,
  `access_code` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  `out_trade_no` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL,
  `trade_no` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  `pay_order_id` int(11) NULL DEFAULT NULL,
  `pay_cfg_uid` int(11) NULL DEFAULT NULL,
  `settle_mode` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'platform',
  `pay_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  `buyer_account` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT '',
  `buyer_password` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT '',
  `school` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  `cid` int(11) NULL DEFAULT NULL,
  `course_name` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  `course_count` int(11) NOT NULL DEFAULT 1,
  `pay_amount` decimal(10, 2) NOT NULL DEFAULT 0.00,
  `cost_amount` decimal(10, 2) NOT NULL DEFAULT 0.00,
  `final_income` decimal(10, 2) NOT NULL DEFAULT 0.00,
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'pending',
  `error_msg` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  `raw_payload` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `pay_time` datetime NULL DEFAULT NULL,
  `complete_time` datetime NULL DEFAULT NULL,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_out_trade_no`(`out_trade_no`) USING BTREE,
  INDEX `idx_merchant_status_time`(`merchant_uid`, `status`, `create_time`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 8 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for qingka_wangke_shop_shezhi
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_shop_shezhi`;
CREATE TABLE `qingka_wangke_shop_shezhi`  (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `uid` int(11) NOT NULL,
  `yqm` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT '',
  `shop_name` varchar(120) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT '在线商城',
  `shop_notice` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL,
  `template` tinyint(1) NOT NULL DEFAULT 1,
  `open_status` tinyint(1) NOT NULL DEFAULT 1,
  `settle_mode` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'platform',
  `tx_account` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  `pay_api_url` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  `pay_pid` varchar(80) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  `pay_key` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  `pay_methods` varchar(120) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'wxpay,alipay',
  `remark` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_uid`(`uid`) USING BTREE,
  UNIQUE INDEX `uk_yqm`(`yqm`) USING BTREE,
  INDEX `idx_open_status`(`open_status`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 3 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for qingka_wangke_shop_wallet
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_shop_wallet`;
CREATE TABLE `qingka_wangke_shop_wallet`  (
  `uid` int(11) NOT NULL,
  `withdrawable` decimal(10, 2) NOT NULL DEFAULT 0.00,
  `frozen` decimal(10, 2) NOT NULL DEFAULT 0.00,
  `total_income` decimal(10, 2) NOT NULL DEFAULT 0.00,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`uid`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for qingka_wangke_shop_withdraw
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_shop_withdraw`;
CREATE TABLE `qingka_wangke_shop_withdraw`  (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `uid` int(11) NOT NULL,
  `amount` decimal(10, 2) NOT NULL DEFAULT 0.00,
  `fee_rate` decimal(5, 2) NOT NULL DEFAULT 0.00,
  `fee_amount` decimal(10, 2) NOT NULL DEFAULT 0.00,
  `net_amount` decimal(10, 2) NOT NULL DEFAULT 0.00,
  `type` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'local',
  `account` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  `status` tinyint(1) NOT NULL DEFAULT 0,
  `remark` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  `operator_uid` int(11) NULL DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `processed_at` datetime NULL DEFAULT NULL,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_uid_status`(`uid`, `status`) USING BTREE,
  INDEX `idx_status_created`(`status`, `created_at`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 2 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for qingka_wangke_sign
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_sign`;
CREATE TABLE `qingka_wangke_sign`  (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `uid` int(11) NOT NULL,
  `date` timestamp NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `reward` decimal(10, 2) NOT NULL DEFAULT 0.00,
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uid_date_unique`(`uid`, `date`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 85 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_sxdk
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_sxdk`;
CREATE TABLE `qingka_wangke_sxdk`  (
  `id` int(9) NOT NULL AUTO_INCREMENT,
  `sxdkId` int(9) NOT NULL,
  `uid` int(9) NOT NULL,
  `platform` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL,
  `phone` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL,
  `password` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL,
  `code` int(2) NOT NULL,
  `wxpush` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  `name` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  `address` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL,
  `up_check_time` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL,
  `down_check_time` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  `check_week` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL,
  `end_time` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL,
  `day_paper` int(2) NOT NULL,
  `week_paper` int(2) NOT NULL,
  `month_paper` int(2) NOT NULL,
  `createTime` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL,
  `updateTime` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `id`(`id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 12 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for qingka_wangke_tzlog
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_tzlog`;
CREATE TABLE `qingka_wangke_tzlog`  (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `rw_id` bigint(20) NULL DEFAULT NULL,
  `rw_no` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL,
  `uid` int(11) NULL DEFAULT NULL,
  `user` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL,
  `channel` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '',
  `receiver` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL,
  `zh_id` bigint(20) NULL DEFAULT NULL,
  `mb_id` bigint(20) NULL DEFAULT NULL,
  `title_text` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL,
  `content_text` mediumtext CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL,
  `request_payload` mediumtext CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL,
  `response_text` mediumtext CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL,
  `attempt_no` int(11) NOT NULL DEFAULT 1,
  `status` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'failed',
  `error_code` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL,
  `error_message` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL,
  `send_time` datetime NULL DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_rw_id`(`rw_id`) USING BTREE,
  INDEX `idx_uid`(`uid`) USING BTREE,
  INDEX `idx_channel_status`(`channel`, `status`) USING BTREE,
  INDEX `idx_send_time`(`send_time`) USING BTREE,
  INDEX `idx_zh_id`(`zh_id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 39 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_tzmb
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_tzmb`;
CREATE TABLE `qingka_wangke_tzmb`  (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `mb_code` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '',
  `mb_name` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '',
  `event_key` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL,
  `title_tpl` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '',
  `content_tpl` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL,
  `channel_default` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT 'showdoc,email,tg',
  `variables_demo` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL,
  `enabled` tinyint(1) NOT NULL DEFAULT 1,
  `is_system` tinyint(1) NOT NULL DEFAULT 0,
  `sort` int(11) NOT NULL DEFAULT 100,
  `remark` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL,
  `created_uid` int(11) NULL DEFAULT NULL,
  `updated_uid` int(11) NULL DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_mb_code`(`mb_code`) USING BTREE,
  INDEX `idx_enabled_sort`(`enabled`, `sort`) USING BTREE,
  INDEX `idx_event_key`(`event_key`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 18 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_tzrw
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_tzrw`;
CREATE TABLE `qingka_wangke_tzrw`  (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `rw_no` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '',
  `rw_type` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'manual',
  `trigger_event` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL,
  `mb_id` bigint(20) NULL DEFAULT NULL,
  `mb_snapshot_title` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL,
  `mb_snapshot_content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL,
  `target_type` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'multi_user',
  `target_uids` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL,
  `channel_list` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'showdoc,email,tg',
  `payload_json` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL,
  `status` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'pending',
  `plan_total` int(11) NOT NULL DEFAULT 0,
  `sent_success` int(11) NOT NULL DEFAULT 0,
  `sent_fail` int(11) NOT NULL DEFAULT 0,
  `sent_skip` int(11) NOT NULL DEFAULT 0,
  `schedule_time` datetime NULL DEFAULT NULL,
  `start_time` datetime NULL DEFAULT NULL,
  `finish_time` datetime NULL DEFAULT NULL,
  `error_msg` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL,
  `created_uid` int(11) NULL DEFAULT NULL,
  `created_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_rw_no`(`rw_no`) USING BTREE,
  INDEX `idx_status_schedule`(`status`, `schedule_time`) USING BTREE,
  INDEX `idx_created_uid_time`(`created_uid`, `created_at`) USING BTREE,
  INDEX `idx_rw_type`(`rw_type`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 18 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_tzzh
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_tzzh`;
CREATE TABLE `qingka_wangke_tzzh`  (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `channel_type` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'email',
  `account_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '',
  `smtp_host` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '',
  `smtp_port` int(11) NOT NULL DEFAULT 465,
  `smtp_secure` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'ssl',
  `smtp_user` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '',
  `smtp_pass` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '',
  `from_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '',
  `from_email` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '',
  `weight` int(11) NOT NULL DEFAULT 1,
  `sort` int(11) NOT NULL DEFAULT 100,
  `daily_limit` int(11) NOT NULL DEFAULT 0,
  `daily_sent` int(11) NOT NULL DEFAULT 0,
  `daily_reset_date` date NULL DEFAULT NULL,
  `status` tinyint(1) NOT NULL DEFAULT 1,
  `fail_streak` int(11) NOT NULL DEFAULT 0,
  `cooldown_until` datetime NULL DEFAULT NULL,
  `last_used_at` datetime NULL DEFAULT NULL,
  `last_success_at` datetime NULL DEFAULT NULL,
  `last_fail_at` datetime NULL DEFAULT NULL,
  `last_error` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL,
  `remark` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_channel_user`(`channel_type`, `smtp_host`, `smtp_user`) USING BTREE,
  INDEX `idx_status_sort`(`status`, `sort`) USING BTREE,
  INDEX `idx_status_cooldown`(`status`, `cooldown_until`) USING BTREE,
  INDEX `idx_last_used`(`last_used_at`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 4 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_user
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_user`;
CREATE TABLE `qingka_wangke_user`  (
  `uid` int(11) NOT NULL AUTO_INCREMENT,
  `uuid` int(11) NULL DEFAULT NULL,
  `user` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `pass` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `name` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `money` decimal(10, 3) NULL DEFAULT 0.000,
  `zcz` varchar(10) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL DEFAULT '0',
  `addprice` decimal(10, 2) NULL DEFAULT NULL,
  `key` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT '0',
  `yqm` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL,
  `yqprice` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT '1.00',
  `notice` text CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL,
  `addtime` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `endtime` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `ip` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `active` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT '1',
  `qq` varchar(100) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL,
  `wx` text CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL,
  `wxshowdoc` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL,
  `tg_bot_token` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL,
  `tg_chat_id` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL,
  `dd` int(20) NOT NULL,
  `kuahu` varchar(225) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `czAuth` varchar(11) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '0',
  `email` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL,
  `user_settings` json NULL,
  `favorite` varchar(1000) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT '',
  PRIMARY KEY (`uid`) USING BTREE,
  INDEX `yqm`(`yqm`) USING BTREE,
  INDEX `uuid`(`uuid`) USING BTREE,
  INDEX `user`(`user`) USING BTREE,
  INDEX `name`(`name`) USING BTREE,
  INDEX `zcz`(`zcz`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 996 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_user_role
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_user_role`;
CREATE TABLE `qingka_wangke_user_role`  (
  `uid` int(11) NOT NULL,
  `role_id` int(11) NOT NULL,
  `created_at` datetime NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`uid`, `role_id`) USING BTREE,
  INDEX `idx_role_id`(`role_id`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_zhiya_config
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_zhiya_config`;
CREATE TABLE `qingka_wangke_zhiya_config`  (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `category_id` int(11) NOT NULL,
  `amount` decimal(10, 2) NOT NULL,
  `discount_rate` decimal(4, 3) NOT NULL,
  `days` int(11) NOT NULL DEFAULT 30,
  `cancel_fee` decimal(4, 3) NOT NULL DEFAULT 0.000,
  `status` tinyint(1) NOT NULL DEFAULT 1,
  `addtime` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_category`(`category_id`) USING BTREE,
  INDEX `idx_status`(`status`) USING BTREE,
  CONSTRAINT `fk_zhiya_config_category` FOREIGN KEY (`category_id`) REFERENCES `qingka_wangke_fenlei` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE = InnoDB AUTO_INCREMENT = 14 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_zhiya_records
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_zhiya_records`;
CREATE TABLE `qingka_wangke_zhiya_records`  (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `uid` int(11) NOT NULL,
  `config_id` int(11) NOT NULL,
  `money` decimal(10, 2) NOT NULL,
  `status` tinyint(1) NOT NULL DEFAULT 1,
  `addtime` datetime NOT NULL,
  `endtime` datetime NOT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_uid`(`uid`) USING BTREE,
  INDEX `idx_config`(`config_id`) USING BTREE,
  INDEX `idx_status`(`status`) USING BTREE,
  INDEX `idx_endtime`(`endtime`) USING BTREE,
  CONSTRAINT `fk_zhiya_records_config` FOREIGN KEY (`config_id`) REFERENCES `qingka_wangke_zhiya_config` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_zhiya_records_user` FOREIGN KEY (`uid`) REFERENCES `qingka_wangke_user` (`uid`) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE = InnoDB AUTO_INCREMENT = 23 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = DYNAMIC;

SET FOREIGN_KEY_CHECKS = 1;


