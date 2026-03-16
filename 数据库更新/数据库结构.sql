/*
 Navicat Premium Dump SQL

 Source Server         : jianguo
 Source Server Type    : MySQL
 Source Server Version : 50726 (5.7.26)
 Source Host           : 127.0.0.1:3306
 Source Schema         : jianguo

 Target Server Type    : MySQL
 Target Server Version : 50726 (5.7.26)
 File Encoding         : 65001

 Date: 10/03/2026 23:26:02
*/

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------
-- Table structure for qingka_wangke_class
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_class`;
CREATE TABLE `qingka_wangke_class`  (
  `cid` int(11) NOT NULL AUTO_INCREMENT COMMENT '网课cid（本地CID）',
  `sort` int(50) NULL DEFAULT NULL COMMENT '排序',
  `name` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '网课平台名字',
  `queryplat` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '查询平台（货源ID）',
  `getnoun` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '查询参数（货源CID）',
  `docking` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '对接平台（货源ID）',
  `noun` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '对接参数（货源CID）',
  `price` decimal(10, 2) NOT NULL DEFAULT 0.00 COMMENT '商品基础售价',
  `yunsuan` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT '*' COMMENT '代理费率运算方式',
  `content` varchar(1000) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '说明（货源content）',
  `addtime` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '添加时间',
  `status` int(11) NULL DEFAULT 1 COMMENT '状态0为下架。1为上架',
  `fenlei` varchar(11) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '分类',
  `nocheck` int(11) NULL DEFAULT 0 COMMENT '是否无查下单',
  `gaimi` tinyint(1) NOT NULL DEFAULT 0 COMMENT '改密显示：0关1开',
  `zanting` tinyint(1) NOT NULL DEFAULT 0 COMMENT '暂停显示：0关1开',
  `rizhi` tinyint(1) NOT NULL DEFAULT 0 COMMENT '日志显示：0关1开',
  `fankui` tinyint(1) NOT NULL DEFAULT 0 COMMENT '反馈显示：0关1开',
  `youxian` tinyint(1) NOT NULL DEFAULT 0 COMMENT '优先上号显示：0关1开',
  `qiehuanxiangmu` tinyint(1) NOT NULL DEFAULT 0 COMMENT '切换项目显示：0关1开',
  `zdyfskg` tinyint(1) NOT NULL DEFAULT 0 COMMENT '分数滑块显示：0关1开',
  `zdysckg` tinyint(1) NOT NULL DEFAULT 0 COMMENT '时长滑块显示：0关1开',
  `kjxxkg` tinyint(1) NOT NULL DEFAULT 0 COMMENT '课件休息开关：0关1开',
  `zhsrzkg` tinyint(1) NOT NULL DEFAULT 0 COMMENT '智慧树日志开关：0关1开',
  `shoudongjiaojuankg` tinyint(1) NOT NULL DEFAULT 0 COMMENT '手动交卷显示：0关1开',
  `anquanmoshikg` tinyint(1) NOT NULL DEFAULT 0 COMMENT '安全模式显示：0关1开',
  PRIMARY KEY (`cid`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 5891 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_class_config
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_class_config`;
CREATE TABLE `qingka_wangke_class_config`  (
  `id` int(11) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `hyid` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '监听的货源ID，逗号分隔，如9013,9023,9024',
  `huoyuan_price_rate` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '各货源价格倍数json，如{\"9013\":7,\"9023\":6.5,\"9024\":5.9}',
  `huoyuan_category_price` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '每货源下各分类单独价格倍数json，如{\"9013\":{\"3\":7,\"4\":5.5}}',
  `huoyuan_price_add` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '各货源固定加额 json',
  `huoyuan_category_add` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '每货源下各分类固定加额 json',
  `huoyuan_category_bind` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '货源分类绑定关系JSON',
  `skip_rule` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '跳过规则json（每货源可独立配置cid、区间、分类）',
  `replace_rule` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '每货源名称前缀替换规则JSON（如{\"9013\":[{\"from\":\"[上游]\",\"to\":\"[前台]\"}]}）',
  `klsjkg` tinyint(1) NULL DEFAULT 0 COMMENT '克隆上架自动启用 1=开 0=关',
  `huoyuan_klsj_map` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '按货源的克隆上架开关，JSON，如：{\"9013\":1,\"9024\":0}',
  `huoyuan_balance_watch_map` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '各货源余额监控开关 JSON，如 {\"9013\":1,\"9024\":0}',
  `huoyuan_balance_threshold_map` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '各货源余额阈值 JSON，如 {\"9013\":20,\"9024\":15}',
  `qzkg` tinyint(1) NULL DEFAULT 1 COMMENT '前缀规则启用开关',
  `tgkg` tinyint(1) NULL DEFAULT 1 COMMENT '跳过规则启用开关',
  `flyskg` tinyint(1) NOT NULL DEFAULT 0 COMMENT '分类运算模式开关（1开0关）',
  `price_mode` tinyint(1) NOT NULL DEFAULT 0 COMMENT '价格运算方式：0=乘法 1=加法 2=乘后加',
  `auto_map_min_samples` int(11) NOT NULL DEFAULT 8 COMMENT '自动映射：最少样本数',
  `auto_map_min_ratio` decimal(3, 2) NOT NULL DEFAULT 0.60 COMMENT '自动映射：纯度阈值，0~1',
  `add_prefix_enabled` tinyint(1) NOT NULL DEFAULT 0 COMMENT '新增前缀总开关 1=开 0=关',
  `add_prefix_by_category` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '按分类的前缀配置JSON，例如：{\"3\":{\"enabled\":1,\"text\":\"【学妹】\"}}',
  `tbms` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT 'full' COMMENT '同步模式 full/incremental',
  `ltxgjg` int(11) NULL DEFAULT 300 COMMENT '同步轮询间隔（秒）',
  `tskg` tinyint(1) NULL DEFAULT 1 COMMENT '推送变更开关 1=开，0=关',
  `sdurl` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT 'Showdoc推送地址',
  `zmsjkg` tinyint(1) NULL DEFAULT 0 COMMENT '6个月未上架自动删除开关',
  `tbjgkg` tinyint(1) NULL DEFAULT 1 COMMENT '同步价格开关，1=开，0=关',
  `tbsmkg` tinyint(1) NULL DEFAULT 1 COMMENT '同步说明开关',
  `tbsjmc` tinyint(1) NULL DEFAULT 0 COMMENT '同步商品名称开关',
  `tbztkg` tinyint(1) NULL DEFAULT 1 COMMENT '同步状态（上下架）开关',
  `qzdqjg` tinyint(1) NULL DEFAULT 0 COMMENT '强制价格对齐，0只涨不降，1强制对齐',
  `remark` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '备注',
  `created_at` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 152 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '商品同步参数及控制配置表（拼音缩写变量版）' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_class_log
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_class_log`;
CREATE TABLE `qingka_wangke_class_log`  (
  `id` int(11) NOT NULL AUTO_INCREMENT COMMENT '主键，自增ID，日志流水号',
  `product_id` int(11) NULL DEFAULT 0 COMMENT '商品ID（本地商品表cid）',
  `huoyuan_id` int(11) NULL DEFAULT 0 COMMENT '货源ID',
  `huoyuan_name` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT '' COMMENT '货源名称',
  `platform_name` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT '' COMMENT '本地商品名',
  `fenlei_id` int(11) NULL DEFAULT 0 COMMENT '本地分类ID',
  `fenlei_name` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT '' COMMENT '本地分类名',
  `action` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT '' COMMENT '操作类型（如:更新价格/上架/下架/删除/克隆上架等）',
  `data_before` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL COMMENT '变更前数据，JSON字符串',
  `data_after` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL COMMENT '变更后数据，JSON字符串',
  `operator` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT '' COMMENT '操作人（自动识别，或auto）',
  `op_time` datetime NULL DEFAULT NULL COMMENT '操作时间',
  `remark` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL COMMENT '备注，记录所有操作与来源',
  `push_status` tinyint(1) NULL DEFAULT 0 COMMENT '推送结果 1=成功 0=失败',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_op_time`(`op_time`) USING BTREE,
  INDEX `idx_action`(`action`) USING BTREE,
  INDEX `idx_product`(`product_id`) USING BTREE,
  INDEX `idx_huoyuan`(`huoyuan_id`) USING BTREE,
  INDEX `idx_operator`(`operator`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 250215 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '商品同步变更日志表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_config
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_config`;
CREATE TABLE `qingka_wangke_config`  (
  `v` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL COMMENT '配置键',
  `k` text CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL COMMENT '配置值',
  PRIMARY KEY (`v`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '系统配置键值表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_dengji
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_dengji`;
CREATE TABLE `qingka_wangke_dengji`  (
  `id` int(11) NOT NULL AUTO_INCREMENT COMMENT '等级ID',
  `sort` int(11) NULL DEFAULT 0 COMMENT '排序',
  `name` varchar(11) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '等级名称',
  `rate` decimal(10, 2) NULL DEFAULT NULL COMMENT '等级费率',
  `money` decimal(10, 2) NULL DEFAULT NULL COMMENT '升级金额门槛',
  `addkf` varchar(11) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '加款客服开关/标识',
  `gjkf` varchar(11) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '改价客服开关/标识',
  `status` varchar(11) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '状态',
  `time` varchar(11) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '添加时间',
  `czAuth` varchar(11) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '0' COMMENT '在线充值权限',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 10 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '代理等级配置表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_emails
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_emails`;
CREATE TABLE `qingka_wangke_emails`  (
  `eid` int(11) NOT NULL AUTO_INCREMENT COMMENT '记录ID',
  `uid` int(11) NULL DEFAULT NULL COMMENT '所属用户UID',
  `status` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '0' COMMENT '发送状态',
  `f` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '发送人账号',
  `f_t` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '发送标题',
  `f_c` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '发送内容',
  `j` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '接收人账号',
  `type` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '标识',
  `addtime` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '添加时间',
  `endtime` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '发送时间',
  `cpid` int(11) NULL DEFAULT NULL COMMENT '关联商品/业务ID',
  `status_t` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '状态备注',
  PRIMARY KEY (`eid`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 34 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '站内信/邮件发送记录表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_fenlei
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_fenlei`;
CREATE TABLE `qingka_wangke_fenlei`  (
  `id` int(11) NOT NULL AUTO_INCREMENT COMMENT '分类ID',
  `sort` int(11) NULL DEFAULT NULL COMMENT '分类排序',
  `top_sort` int(11) NOT NULL DEFAULT 0 COMMENT '推荐置顶排序（数值越小越靠前）',
  `name` varchar(11) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '分类名称',
  `status` varchar(11) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '分类状态 status=1是显示/status=0是不显示',
  `tjxm` tinyint(1) NOT NULL DEFAULT 0 COMMENT '推荐项目，1=推荐 / 0=不推荐',
  `tj_expires_at` datetime NULL DEFAULT NULL COMMENT '推荐到期时间',
  `tags_json` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL COMMENT '推荐标签JSON数组',
  `time` varchar(11) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '分类添加时间',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 25 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_gongdan
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_gongdan`;
CREATE TABLE `qingka_wangke_gongdan`  (
  `gid` int(11) NOT NULL AUTO_INCREMENT COMMENT '工单id',
  `uid` int(3) NULL DEFAULT NULL COMMENT '用户uid',
  `assignee` int(11) NULL DEFAULT NULL COMMENT '指派人UID（客服/管理员）',
  `region` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '工单类型',
  `priority` enum('low','normal','high','urgent') CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT 'normal' COMMENT '优先级：low/normal/high/urgent',
  `title` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '工单标题',
  `content` varchar(6666) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '工单内容',
  `state` varchar(11) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '工单状态',
  `addtime` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '添加时间',
  `created_at` datetime NULL DEFAULT NULL COMMENT '创建时间（补充，兼容addtime）',
  `updated_at` datetime NULL DEFAULT NULL COMMENT '最近一次更新时间（任意字段或消息变更）',
  `last_message_at` datetime NULL DEFAULT NULL COMMENT '最后一条消息时间（派生）',
  `last_message_from` enum('user','agent','system') CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '最后一条消息来自：user/agent/system（派生）',
  `last_snippet` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '最新消息摘要（派生，便于列表展示）',
  `closed_at` datetime NULL DEFAULT NULL COMMENT '关闭/完结时间',
  `close_reason` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '关闭/完结原因（可为空）',
  `unread_user` int(11) NOT NULL DEFAULT 0 COMMENT '对用户侧未读消息数（客服发的消息数累加）',
  `unread_agent` int(11) NOT NULL DEFAULT 0 COMMENT '对客服侧未读消息数（用户发的消息数累加）',
  `last_read_user_at` datetime NULL DEFAULT NULL COMMENT '用户端最近阅读时间',
  `last_read_agent_at` datetime NULL DEFAULT NULL COMMENT '客服端最近阅读时间',
  `version` int(11) NOT NULL DEFAULT 0 COMMENT '乐观锁版本号，每次写入+1',
  `oid` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '绑定订单号',
  `tags` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '标签（逗号分隔），例：售后,退款,bug',
  `chat` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '聊天记录(JSON)',
  `images` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '工单图片(JSON数组，保存路径)',
  PRIMARY KEY (`gid`) USING BTREE,
  INDEX `idx_state`(`state`) USING BTREE,
  INDEX `idx_region`(`region`) USING BTREE,
  INDEX `idx_uid`(`uid`) USING BTREE,
  INDEX `idx_assignee`(`assignee`) USING BTREE,
  INDEX `idx_addtime`(`addtime`) USING BTREE,
  INDEX `idx_last_message_at`(`last_message_at`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 50 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_gonggao
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_gonggao`;
CREATE TABLE `qingka_wangke_gonggao`  (
  `id` int(11) NOT NULL AUTO_INCREMENT COMMENT '公告ID',
  `title` text CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL COMMENT '标题',
  `content` text CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL COMMENT '内容',
  `time` text CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL COMMENT '添加时间',
  `uid` int(11) NOT NULL COMMENT '用户uid',
  `status` varchar(11) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL COMMENT '状态',
  `zhiding` varchar(11) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL COMMENT '是否置顶：0是不置顶，1是置顶',
  `author` varchar(255) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL COMMENT '作者',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 6 CHARACTER SET = utf8 COLLATE = utf8_general_ci COMMENT = '系统公告表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_help
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_help`;
CREATE TABLE `qingka_wangke_help`  (
  `id` int(11) NOT NULL AUTO_INCREMENT COMMENT '帮助ID',
  `title` varchar(500) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '标题',
  `content` varchar(6666) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '内容',
  `addTime` varchar(100) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '添加时间',
  `upTime` varchar(100) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '更新时间',
  `ip` varchar(50) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '操作IP',
  `sort` varchar(9000) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '排序值',
  `status` varchar(10) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '状态',
  `readUIDS` varchar(4000) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '已读用户UID列表',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 6 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '帮助文档表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_homenotice
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_homenotice`;
CREATE TABLE `qingka_wangke_homenotice`  (
  `id` int(11) NOT NULL AUTO_INCREMENT COMMENT '公告ID',
  `sort` int(50) NULL DEFAULT 10 COMMENT '排序值',
  `status` varchar(20) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '状态',
  `title` varchar(250) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '标题',
  `content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '内容',
  `author` varchar(100) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '作者',
  `top` varchar(10) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '是否置顶（0否1是）',
  `addtime` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '添加时间',
  `uptime` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '更新时间',
  `readUIDS` varchar(4000) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '已读用户UID列表',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 18 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '首页公告表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_huodong
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_huodong`;
CREATE TABLE `qingka_wangke_huodong`  (
  `id` bigint(20) UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '记录ID',
  `uid` int(11) NOT NULL DEFAULT 0 COMMENT '用户ID',
  `hid` int(11) NOT NULL DEFAULT 0 COMMENT '活动ID',
  `reward` decimal(18, 2) NOT NULL DEFAULT 0.00 COMMENT '领取金币(快照)',
  `addtime` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '领取时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_uid_hid`(`uid`, `hid`) USING BTREE,
  INDEX `idx_hid`(`hid`) USING BTREE,
  INDEX `idx_uid_time`(`uid`, `addtime`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 3 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '活动领取记录表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_huodongpz
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_huodongpz`;
CREATE TABLE `qingka_wangke_huodongpz`  (
  `hid` int(11) NOT NULL AUTO_INCREMENT COMMENT '活动ID',
  `title` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT '标题',
  `type` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT '类型',
  `content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '活动说明/领取说明',
  `require_value` decimal(18, 2) NOT NULL DEFAULT 0.00 COMMENT '达标值',
  `reward` decimal(18, 2) NOT NULL DEFAULT 0.00 COMMENT '奖励金币',
  `start_time` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '开始时间(YYYY-MM-DD HH:MM:SS 可空)',
  `end_time` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '结束时间(YYYY-MM-DD HH:MM:SS 可空)',
  `status` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '1' COMMENT '状态：1启用 0禁用',
  `sort` int(11) NOT NULL DEFAULT 0 COMMENT '排序',
  `addtime` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '添加时间',
  `endtime` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '修改时间',
  PRIMARY KEY (`hid`) USING BTREE,
  INDEX `idx_status_sort`(`status`, `sort`) USING BTREE,
  INDEX `idx_type`(`type`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 4 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '活动配置表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_huoyuan
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_huoyuan`;
CREATE TABLE `qingka_wangke_huoyuan`  (
  `hid` int(11) NOT NULL AUTO_INCREMENT COMMENT '货源ID',
  `pt` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '平台类型',
  `name` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '平台名称（注释）',
  `url` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '货源网址--不带http|https 顶级（对接地址URL）',
  `user` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '货源账号（对接UID）',
  `pass` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '货源密码（对接KEY）',
  `token` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '货源旧版密码（27模板密码）',
  `ip` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '对接IP',
  `cookie` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '对接在线状态',
  `money` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '货源余额（上游余额money）',
  `moneyyz` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '余额预警阈值',
  `status` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT '0' COMMENT '对接状态（0是正常1是禁用）',
  `addtime` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '添加货源时间',
  `endtime` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '货源刷新时间',
  `rzfs` tinyint(1) NOT NULL DEFAULT 1 COMMENT '认证方式：1=uidkey_cs 2=token_cs 3=token_tou 4=cookie',
  `gonggong_cs` json NULL COMMENT '公共请求参数JSON',
  `gonggong_tou` json NULL COMMENT '公共请求头JSON',
  `chake_kg` tinyint(1) NOT NULL DEFAULT 1 COMMENT '查课接口开关：0=关 1=开',
  `chake_pz` json NULL COMMENT '查课接口配置JSON',
  `xiadan_kg` tinyint(1) NOT NULL DEFAULT 1 COMMENT '下单接口开关：0=关 1=开',
  `xiadan_pz` json NULL COMMENT '下单接口配置JSON',
  `jindu_kg` tinyint(1) NOT NULL DEFAULT 1 COMMENT '进度接口开关：0=关 1=开',
  `jindu_pz` json NULL COMMENT '进度接口配置JSON',
  `bushua_kg` tinyint(1) NOT NULL DEFAULT 1 COMMENT '补刷接口开关：0=关 1=开',
  `bushua_pz` json NULL COMMENT '补刷接口配置JSON',
  `gaimi_kg` tinyint(1) NOT NULL DEFAULT 0 COMMENT '改密接口开关：0=关 1=开',
  `gaimi_pz` json NULL COMMENT '改密接口配置JSON',
  `zanting_kg` tinyint(1) NOT NULL DEFAULT 0 COMMENT '暂停接口开关：0=关 1=开',
  `zanting_pz` json NULL COMMENT '暂停接口配置JSON',
  `rizhi_kg` tinyint(1) NOT NULL DEFAULT 0 COMMENT '日志接口开关：0=关 1=开',
  `rizhi_pz` json NULL COMMENT '日志接口配置JSON',
  `fankui_kg` tinyint(1) NOT NULL DEFAULT 0 COMMENT '反馈接口开关：0=关 1=开',
  `fankui_pz` json NULL COMMENT '反馈接口配置JSON',
  `yue_kg` tinyint(1) NOT NULL DEFAULT 0 COMMENT '余额接口开关：0=关 1=开',
  `yue_pz` json NULL COMMENT '余额接口配置JSON',
  `youxian_kg` tinyint(1) NOT NULL DEFAULT 0 COMMENT '优先接口开关：0=关 1=开',
  `youxian_pz` json NULL COMMENT '优先接口配置JSON',
  `qiehuanxiangmu_kg` tinyint(1) NOT NULL DEFAULT 0 COMMENT '切换项目接口开关：0=关 1=开',
  `qiehuanxiangmu_pz` json NULL COMMENT '切换项目接口配置JSON',
  `zt` tinyint(1) NOT NULL DEFAULT 1 COMMENT '模板状态：0=关 1=开',
  `beizhu` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '模板备注',
  PRIMARY KEY (`hid`) USING BTREE,
  INDEX `idx_huoyuan_pt_status`(`pt`, `status`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 9042 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_kami
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_kami`;
CREATE TABLE `qingka_wangke_kami`  (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `codeKey` text CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL COMMENT '加密秘钥',
  `code` varchar(250) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '卡密',
  `price` varchar(6000) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '单价',
  `status` varchar(50) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '状态 0=已使用 1=未使用 2=已过期',
  `user` varchar(250) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '使用者账号=user表里面的user',
  `user_uid` varchar(250) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '使用者UID',
  `usetime` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '使用时间',
  `addtime` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '生成时间',
  `uptime` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '更新时间',
  `onlynum` varchar(6000) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '限制使用次数',
  `endtime` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '截止时间',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1196 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '卡密管理表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_log
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_log`;
CREATE TABLE `qingka_wangke_log`  (
  `id` int(11) NOT NULL AUTO_INCREMENT COMMENT '日志ID',
  `uid` int(11) NULL DEFAULT NULL COMMENT '用户uid',
  `type` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '日志类型',
  `text` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '日志操作内容',
  `money` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '操作扣除用户余额',
  `smoney` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '操作后用户剩余余额',
  `ip` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '用户操作ip',
  `city` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL DEFAULT '' COMMENT '城市',
  `address` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL DEFAULT '' COMMENT '地区/地址',
  `addtime` timestamp NULL DEFAULT CURRENT_TIMESTAMP COMMENT '用户操作时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_ip`(`ip`) USING BTREE,
  INDEX `idx_city`(`city`) USING BTREE,
  INDEX `idx_address`(`address`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 576847 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '用户操作日志表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_login_log
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_login_log`;
CREATE TABLE `qingka_wangke_login_log`  (
  `id` int(11) NOT NULL AUTO_INCREMENT COMMENT '日志ID',
  `uid` int(11) NOT NULL DEFAULT 0 COMMENT '用户UID',
  `user` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT '' COMMENT '登录账号',
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT '0' COMMENT '登录状态（0失败1成功）',
  `ip` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT '' COMMENT '登录IP',
  `message` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT '' COMMENT '结果说明',
  `addtime` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT '' COMMENT '记录时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_uid`(`uid`) USING BTREE,
  INDEX `idx_user`(`user`) USING BTREE,
  INDEX `idx_addtime`(`addtime`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 345 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '登录日志表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_menus
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_menus`;
CREATE TABLE `qingka_wangke_menus`  (
  `id` int(11) NOT NULL AUTO_INCREMENT COMMENT '菜单ID',
  `pid` int(11) NOT NULL DEFAULT 0 COMMENT '父级菜单ID（0为顶级）',
  `name` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT '' COMMENT '菜单名称',
  `type` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'menu' COMMENT '节点类型（menu目录/button按钮/link外链）',
  `path` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT '' COMMENT '路由路径',
  `component` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '前端组件路径',
  `redirect` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '路由重定向',
  `auth_code` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '权限标识编码',
  `status` int(11) NOT NULL DEFAULT 1 COMMENT '状态：1启用 0禁用',
  `sort` int(11) NOT NULL DEFAULT 0 COMMENT '排序值（越小越靠前）',
  `meta` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL COMMENT '前端扩展元数据JSON',
  `permission_mode` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'custom' COMMENT '权限定义模式：none/custom',
  `created_at` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_pid`(`pid`) USING BTREE,
  INDEX `idx_status`(`status`) USING BTREE,
  INDEX `idx_sort`(`sort`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 151 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '系统菜单表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_mijia
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_mijia`;
CREATE TABLE `qingka_wangke_mijia`  (
  `mid` int(11) NOT NULL AUTO_INCREMENT COMMENT '密价ID',
  `uid` int(11) NULL DEFAULT NULL COMMENT '代理UID',
  `cid` int(11) NULL DEFAULT NULL COMMENT '商品CID',
  `mode` tinyint(2) NOT NULL DEFAULT 0 COMMENT '密价类型:0直接定价,1加法,2减法,3乘法,4除法,5折扣(百分比)',
  `price` decimal(18, 6) NOT NULL DEFAULT 0.000000 COMMENT '密价值(按mode解释)',
  `addtime` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `uptime` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`mid`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 28 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '代理商品密价设置表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_order
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_order`;
CREATE TABLE `qingka_wangke_order`  (
  `oid` int(11) NOT NULL AUTO_INCREMENT COMMENT '订单ID',
  `uid` int(11) NOT NULL COMMENT '下单代理UID',
  `cid` int(11) NOT NULL COMMENT '平台CID',
  `fenlei` int(11) NOT NULL COMMENT '分类ID',
  `hid` int(11) NOT NULL COMMENT '接口ID（货源ID）',
  `yid` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL COMMENT '对接站订单ID',
  `noun` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL COMMENT '对接标识（货源CID）',
  `ptname` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL COMMENT '平台名字',
  `school` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL COMMENT '学校',
  `name` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL COMMENT '姓名',
  `user` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL COMMENT '账号',
  `pass` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL COMMENT '密码',
  `phone` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL COMMENT '手机号',
  `kcname` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL COMMENT '课程名字',
  `kcid` text CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL COMMENT '课程ID',
  `status` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL DEFAULT '待处理' COMMENT '订单状态',
  `dockstatus` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL DEFAULT '0' COMMENT '对接状态 0待 1成  2失 3重复 4取消',
  `process` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL COMMENT '进度',
  `remarks` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL COMMENT '备注',
  `jindutiao` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL COMMENT '自营进度条',
  `fees` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL COMMENT '扣费',
  `addtime` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL COMMENT '添加时间',
  `uptime` varchar(225) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL COMMENT '更新时间',
  `bsnum` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL DEFAULT '0' COMMENT '补刷次数',
  `shichang` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL COMMENT '时长',
  `score` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL COMMENT '分数',
  `xiuxi` int(11) NOT NULL DEFAULT 0 COMMENT '课件休息时长（数字）',
  `ip` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL COMMENT '下单ip',
  `courseStartTime` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL COMMENT '课程开始时间',
  `courseEndTime` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL COMMENT '课程结束时间',
  `examStartTime` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL COMMENT '考试开始时间',
  `chapterCount` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL COMMENT '总章数',
  `unfinishedChapterCount` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL COMMENT '剩余章数',
  `cookie` text CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL COMMENT 'cookie',
  `examEndTime` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL COMMENT '考试结束时间',
  `dlip` text CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL COMMENT '代理ip',
  `dakatime` text CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL COMMENT '打卡时间记录',
  `leixing` varchar(11) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL COMMENT '类型',
  `docknum` int(1) NULL DEFAULT 0 COMMENT '对接重试次数/标记',
  `jiaojuan` varchar(10) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '是否交卷：可空或true（true=不自动交卷，非必传）',
  `anquan` varchar(10) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '安全模式：可空或true（true=开启安全模式，非必传）',
  `wuchake` varchar(225) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL COMMENT '无查课下单标识1为无查课订单',
  `pushEmail` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT '' COMMENT '邮箱推送地址',
  `pushEmailStatus` varchar(50) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT '0' COMMENT '邮箱推送状态（0待推送/1成功/2失败）',
  `showdoc_push_url` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT '' COMMENT 'ShowDoc推送地址',
  `pushShowdocStatus` varchar(50) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT '0' COMMENT 'ShowDoc推送状态（0待推送/1成功/2失败）',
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
  INDEX `idx_uid_addtime`(`uid`, `addtime`) USING BTREE,
  INDEX `idx_status`(`status`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 264163 CHARACTER SET = utf8 COLLATE = utf8_unicode_ci COMMENT = '网课订单表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_pay
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_pay`;
CREATE TABLE `qingka_wangke_pay`  (
  `oid` int(11) NOT NULL AUTO_INCREMENT COMMENT '充值订单ID',
  `out_trade_no` varchar(64) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '订单编号',
  `trade_no` varchar(100) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '订单回调编号',
  `type` varchar(20) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '订单类型',
  `uid` int(11) NULL DEFAULT NULL COMMENT '用户uid',
  `num` int(11) NULL DEFAULT 1 COMMENT '充值金额',
  `addtime` datetime NULL DEFAULT NULL COMMENT '订单创建时间',
  `endtime` datetime NULL DEFAULT NULL COMMENT '订单支付时间',
  `name` varchar(64) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '订单备注',
  `money` varchar(32) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '充值金额',
  `ip` varchar(20) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT 'ip地址',
  `domain` varchar(64) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '订单来源地址',
  `status` int(11) NULL DEFAULT NULL COMMENT '订单状态/0是未支付/1是已支付',
  `money2` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '代理商城收支',
  `payUser` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '支付账号/付款人标识',
  PRIMARY KEY (`oid`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1364 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '在线充值订单表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_push_logs
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_push_logs`;
CREATE TABLE `qingka_wangke_push_logs`  (
  `id` int(11) NOT NULL AUTO_INCREMENT COMMENT '推送ID',
  `order_id` int(11) NULL DEFAULT NULL COMMENT '订单ID',
  `uid` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '用户UID',
  `type` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '推送类型',
  `receiver_email` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '接收人邮箱',
  `receiver_uid` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '接收人微信uid',
  `showdoc_url` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT 'ShowDoc推送地址',
  `content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL COMMENT '推送内容',
  `status` enum('成功','失败') CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '推送状态',
  `created_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP COMMENT '推送时间',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 354 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '订单消息推送日志表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_role
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_role`;
CREATE TABLE `qingka_wangke_role`  (
  `id` int(11) NOT NULL AUTO_INCREMENT COMMENT '角色ID',
  `role_key` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '角色标识',
  `role_name` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT '' COMMENT '角色名称',
  `description` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT '' COMMENT '角色说明',
  `status` int(11) NOT NULL DEFAULT 1 COMMENT '状态：1启用 0禁用',
  `enabled` tinyint(1) NOT NULL DEFAULT 1 COMMENT '启用标记：1启用 0禁用',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `create_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'system' COMMENT '创建人',
  `update_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'system' COMMENT '更新人',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_role_key`(`role_key`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 37 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '角色表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_role_menu_auth
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_role_menu_auth`;
CREATE TABLE `qingka_wangke_role_menu_auth`  (
  `role_id` int(11) NOT NULL COMMENT '角色ID',
  `menu_id` int(11) NOT NULL COMMENT '菜单ID',
  `grant_type` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'button' COMMENT 'menu/button/module/api/data',
  `auth_mark` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '按钮权限标识',
  `grant_value` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '扩展值',
  `status` tinyint(1) NOT NULL DEFAULT 1 COMMENT '1有效 0禁用',
  `created_at` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '授权时间',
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
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '角色与菜单按钮权限关联表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_rw_pz
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_rw_pz`;
CREATE TABLE `qingka_wangke_rw_pz`  (
  `id` bigint(20) UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `rwbm` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '任务编码（如：tjddbm）',
  `rwmc` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '任务名称（中文）',
  `rwlx` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '任务类型（拼音缩写，如：tjdd）',
  `sfkq` tinyint(1) NOT NULL DEFAULT 1 COMMENT '是否开启：1开0关',
  `zxzq` int(11) NOT NULL DEFAULT 60 COMMENT '执行周期（秒）',
  `plsl` int(11) NOT NULL DEFAULT 200 COMMENT '批量数量',
  `zdcs` int(11) NOT NULL DEFAULT 5 COMMENT '最大重试次数',
  `kzcs` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL COMMENT '扩展参数JSON',
  `cjr` int(11) NULL DEFAULT NULL COMMENT '创建人UID',
  `gxr` int(11) NULL DEFAULT NULL COMMENT '更新人UID',
  `cjsj` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `gxsj` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_rwbm`(`rwbm`) USING BTREE,
  INDEX `idx_rwlx`(`rwlx`) USING BTREE,
  INDEX `idx_sfkq`(`sfkq`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 4 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '任务中心-任务配置表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_rw_rz
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_rw_rz`;
CREATE TABLE `qingka_wangke_rw_rz`  (
  `id` bigint(20) UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `rwbm` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '任务编码',
  `rwmc` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '任务名称',
  `rwlx` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '任务类型',
  `zt` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'success' COMMENT '执行状态：running/success/partial/failed/skipped',
  `clsl` int(11) NOT NULL DEFAULT 0 COMMENT '处理数量',
  `cgsl` int(11) NOT NULL DEFAULT 0 COMMENT '成功数量',
  `sbsl` int(11) NOT NULL DEFAULT 0 COMMENT '失败数量',
  `hsms` bigint(20) NOT NULL DEFAULT 0 COMMENT '耗时毫秒',
  `zxxx` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT '' COMMENT '执行信息',
  `tjdl` int(11) NOT NULL DEFAULT 0 COMMENT '提交队列长度',
  `tbdl` int(11) NOT NULL DEFAULT 0 COMMENT '同步队列长度',
  `pldl` int(11) NOT NULL DEFAULT 0 COMMENT '批量队列长度',
  `cfsj` datetime NOT NULL COMMENT '触发时间',
  `jssj` datetime NULL DEFAULT NULL COMMENT '结束时间',
  `cflx` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'auto' COMMENT '触发类型：auto/manual',
  `cjr` int(11) NULL DEFAULT NULL COMMENT '创建人UID',
  `cjsj` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_rwbm_cfsj`(`rwbm`, `cfsj`) USING BTREE,
  INDEX `idx_rwlx_cfsj`(`rwlx`, `cfsj`) USING BTREE,
  INDEX `idx_zt_cfsj`(`zt`, `cfsj`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 79354 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '任务中心-执行日志表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_rw_rzmx
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_rw_rzmx`;
CREATE TABLE `qingka_wangke_rw_rzmx`  (
  `id` bigint(20) UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `rzid` bigint(20) UNSIGNED NOT NULL COMMENT '执行日志ID（关联 qingka_wangke_rw_rz.id）',
  `rwbm` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '任务编码',
  `ddid` int(11) NULL DEFAULT NULL COMMENT '订单ID',
  `mxzt` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '明细状态：success/failed/skipped/summary',
  `mxlx` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'other' COMMENT '明细类型：submit/sync/retry/refund/repair/summary/other',
  `nr` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '明细内容',
  `status` tinyint(1) NOT NULL DEFAULT 0 COMMENT '变化展示状态：1=有变化 0=无变化',
  `order_status` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT '' COMMENT '订单状态（变化后）',
  `order_process` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT '' COMMENT '订单进度（变化后）',
  `order_remarks` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL COMMENT '订单日志（变化后）',
  `xqjson` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL COMMENT '附加明细JSON',
  `cjsj` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_rzid_mxzt`(`rzid`, `mxzt`) USING BTREE,
  INDEX `idx_rzid_mxlx`(`rzid`, `mxlx`) USING BTREE,
  INDEX `idx_ddid`(`ddid`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 178611 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '任务中心-执行明细表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_sign
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_sign`;
CREATE TABLE `qingka_wangke_sign`  (
  `id` int(11) NOT NULL AUTO_INCREMENT COMMENT '记录ID',
  `uid` int(11) NOT NULL COMMENT '用户UID',
  `date` timestamp NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '签到时间',
  `reward` decimal(10, 2) NOT NULL DEFAULT 0.00 COMMENT '签到奖励金额',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uid_date_unique`(`uid`, `date`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 73 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '用户签到记录表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_tzlog
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_tzlog`;
CREATE TABLE `qingka_wangke_tzlog`  (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '日志ID',
  `rw_id` bigint(20) NULL DEFAULT NULL COMMENT '任务ID',
  `rw_no` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '任务编号',
  `uid` int(11) NULL DEFAULT NULL COMMENT '接收用户UID',
  `user` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '接收用户账号',
  `channel` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT '发送通道：showdoc/email/tg',
  `receiver` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '接收地址（邮箱/ShowDoc地址/ChatID）',
  `zh_id` bigint(20) NULL DEFAULT NULL COMMENT '使用账号池ID（邮件通道）',
  `mb_id` bigint(20) NULL DEFAULT NULL COMMENT '模板ID',
  `title_text` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '发送标题',
  `content_text` mediumtext CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '发送内容',
  `request_payload` mediumtext CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '请求参数快照',
  `response_text` mediumtext CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '响应结果原文',
  `attempt_no` int(11) NOT NULL DEFAULT 1 COMMENT '重试次数（第几次尝试）',
  `status` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'failed' COMMENT '发送状态：success成功/failed失败/skipped跳过',
  `error_code` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '错误码',
  `error_message` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '错误信息',
  `send_time` datetime NULL DEFAULT NULL COMMENT '发送时间',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_rw_id`(`rw_id`) USING BTREE,
  INDEX `idx_uid`(`uid`) USING BTREE,
  INDEX `idx_channel_status`(`channel`, `status`) USING BTREE,
  INDEX `idx_send_time`(`send_time`) USING BTREE,
  INDEX `idx_zh_id`(`zh_id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 8 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '通知日志（逐条发送记录）' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_tzmb
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_tzmb`;
CREATE TABLE `qingka_wangke_tzmb`  (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '模板ID',
  `mb_code` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT '模板编码（唯一）',
  `mb_name` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT '模板名称',
  `event_key` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '绑定事件标识（可空）',
  `title_tpl` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT '标题模板（支持变量）',
  `content_tpl` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '内容模板（支持变量）',
  `channel_default` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT 'showdoc,email,tg' COMMENT '默认通道列表（逗号分隔）',
  `variables_demo` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '变量示例JSON',
  `enabled` tinyint(1) NOT NULL DEFAULT 1 COMMENT '是否启用：1启用 0禁用',
  `is_system` tinyint(1) NOT NULL DEFAULT 0 COMMENT '系统模板：1是 0否',
  `sort` int(11) NOT NULL DEFAULT 100 COMMENT '排序（值越小越靠前）',
  `remark` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '备注',
  `created_uid` int(11) NULL DEFAULT NULL COMMENT '创建人UID',
  `updated_uid` int(11) NULL DEFAULT NULL COMMENT '最后修改人UID',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_mb_code`(`mb_code`) USING BTREE,
  INDEX `idx_enabled_sort`(`enabled`, `sort`) USING BTREE,
  INDEX `idx_event_key`(`event_key`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 18 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '通知模板' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_tzrw
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_tzrw`;
CREATE TABLE `qingka_wangke_tzrw`  (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '任务ID',
  `rw_no` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT '任务编号（唯一）',
  `rw_type` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'manual' COMMENT '任务类型：trigger触发/manual手动/broadcast群发',
  `trigger_event` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '触发事件标识（触发式任务用）',
  `mb_id` bigint(20) NULL DEFAULT NULL COMMENT '模板ID（可空）',
  `mb_snapshot_title` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '模板标题快照',
  `mb_snapshot_content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '模板内容快照',
  `target_type` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'multi_user' COMMENT '目标类型：all_agent全部代理/single_user单用户/multi_user多用户',
  `target_uids` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '目标UID列表（JSON数组）',
  `channel_list` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'showdoc,email,tg' COMMENT '发送通道列表（逗号分隔）',
  `payload_json` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '任务附加参数JSON',
  `status` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'pending' COMMENT '任务状态：pending待发/running发送中/completed完成/failed失败/canceled取消',
  `plan_total` int(11) NOT NULL DEFAULT 0 COMMENT '计划发送总数',
  `sent_success` int(11) NOT NULL DEFAULT 0 COMMENT '发送成功数',
  `sent_fail` int(11) NOT NULL DEFAULT 0 COMMENT '发送失败数',
  `sent_skip` int(11) NOT NULL DEFAULT 0 COMMENT '跳过发送数',
  `schedule_time` datetime NULL DEFAULT NULL COMMENT '计划执行时间（可空）',
  `start_time` datetime NULL DEFAULT NULL COMMENT '开始执行时间',
  `finish_time` datetime NULL DEFAULT NULL COMMENT '结束执行时间',
  `error_msg` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '任务错误信息',
  `created_uid` int(11) NULL DEFAULT NULL COMMENT '创建人UID',
  `created_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '创建人名称',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_rw_no`(`rw_no`) USING BTREE,
  INDEX `idx_status_schedule`(`status`, `schedule_time`) USING BTREE,
  INDEX `idx_created_uid_time`(`created_uid`, `created_at`) USING BTREE,
  INDEX `idx_rw_type`(`rw_type`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 7 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '通知任务' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_tzzh
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_tzzh`;
CREATE TABLE `qingka_wangke_tzzh`  (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '账号池ID',
  `channel_type` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'email' COMMENT '通道类型：当前仅 email',
  `account_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT '账号名称（管理端显示名）',
  `smtp_host` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT 'SMTP服务器地址',
  `smtp_port` int(11) NOT NULL DEFAULT 465 COMMENT 'SMTP端口',
  `smtp_secure` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'ssl' COMMENT 'SMTP加密方式：ssl/tls/none',
  `smtp_user` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT 'SMTP账号',
  `smtp_pass` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT 'SMTP密码或授权码（建议加密后保存）',
  `from_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT '发件人名称',
  `from_email` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT '发件人邮箱',
  `weight` int(11) NOT NULL DEFAULT 1 COMMENT '权重（值越大优先级越高）',
  `sort` int(11) NOT NULL DEFAULT 100 COMMENT '排序（值越小越靠前）',
  `daily_limit` int(11) NOT NULL DEFAULT 0 COMMENT '每日发送上限（0表示不限制）',
  `daily_sent` int(11) NOT NULL DEFAULT 0 COMMENT '当日已发送数量',
  `daily_reset_date` date NULL DEFAULT NULL COMMENT '当日计数重置日期',
  `status` tinyint(1) NOT NULL DEFAULT 1 COMMENT '状态：1启用 0禁用',
  `fail_streak` int(11) NOT NULL DEFAULT 0 COMMENT '连续失败次数',
  `cooldown_until` datetime NULL DEFAULT NULL COMMENT '熔断冷却截止时间',
  `last_used_at` datetime NULL DEFAULT NULL COMMENT '最近一次使用时间',
  `last_success_at` datetime NULL DEFAULT NULL COMMENT '最近一次成功时间',
  `last_fail_at` datetime NULL DEFAULT NULL COMMENT '最近一次失败时间',
  `last_error` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '最近一次失败原因',
  `remark` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_channel_user`(`channel_type`, `smtp_host`, `smtp_user`) USING BTREE,
  INDEX `idx_status_sort`(`status`, `sort`) USING BTREE,
  INDEX `idx_status_cooldown`(`status`, `cooldown_until`) USING BTREE,
  INDEX `idx_last_used`(`last_used_at`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 4 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '通知账号池（平台邮箱池）' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_user
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_user`;
CREATE TABLE `qingka_wangke_user`  (
  `uid` int(11) NOT NULL AUTO_INCREMENT COMMENT '用户ID',
  `uuid` int(11) NULL DEFAULT NULL COMMENT '上级ID',
  `user` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '账号',
  `pass` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '密码',
  `name` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '昵称',
  `money` decimal(10, 3) NULL DEFAULT 0.000 COMMENT '账户余额',
  `zcz` varchar(10) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL DEFAULT '0' COMMENT '总充值',
  `addprice` decimal(10, 2) NULL DEFAULT NULL COMMENT '费率',
  `key` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT '0' COMMENT '秘钥',
  `yqm` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL COMMENT '邀请码',
  `yqprice` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT '1.00' COMMENT '邀请单价',
  `notice` text CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL COMMENT '公告',
  `addtime` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '添加时间',
  `endtime` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '登出时间',
  `ip` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT '登录IP',
  `active` varchar(255) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT '1' COMMENT '状态',
  `qq` varchar(100) CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL DEFAULT NULL COMMENT 'QQ',
  `wx` text CHARACTER SET utf8 COLLATE utf8_unicode_ci NULL COMMENT '微信',
  `wxshowdoc` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT 'ShowDoc 推送地址或 token',
  `tg_bot_token` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT 'TG机器人Token（用户自填）',
  `tg_chat_id` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT 'TG聊天ID（用户自填）',
  `dd` int(20) NOT NULL COMMENT '订单总数',
  `wxpush` varchar(225) CHARACTER SET utf8 COLLATE utf8_unicode_ci NOT NULL COMMENT '微信推送标识（WxPusher UID）',
  `feishukey` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT '' COMMENT '飞书Key',
  `kuahu` varchar(225) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '跨户充值权限（0是无权限/1是有跨户充值权限）',
  `czAuth` varchar(11) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '0' COMMENT '在线充值权限',
  `email` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '邮箱',
  `user_settings` json NULL COMMENT '用户个性化设置JSON',
  PRIMARY KEY (`uid`) USING BTREE,
  INDEX `yqm`(`yqm`) USING BTREE,
  INDEX `uuid`(`uuid`) USING BTREE,
  INDEX `user`(`user`) USING BTREE,
  INDEX `name`(`name`) USING BTREE,
  INDEX `zcz`(`zcz`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 996 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '用户表（代理/管理员）' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_user_role
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_user_role`;
CREATE TABLE `qingka_wangke_user_role`  (
  `uid` int(11) NOT NULL COMMENT '用户UID',
  `role_id` int(11) NOT NULL COMMENT '角色ID',
  `created_at` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '授权时间',
  PRIMARY KEY (`uid`, `role_id`) USING BTREE,
  INDEX `idx_role_id`(`role_id`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '用户与角色关联表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_zhiya_config
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_zhiya_config`;
CREATE TABLE `qingka_wangke_zhiya_config`  (
  `id` int(11) NOT NULL AUTO_INCREMENT COMMENT '配置ID',
  `category_id` int(11) NOT NULL COMMENT '分类ID',
  `amount` decimal(10, 2) NOT NULL COMMENT '质押金额',
  `discount_rate` decimal(4, 3) NOT NULL COMMENT '折扣率 (0~1, 如0.8=8折)',
  `days` int(11) NOT NULL DEFAULT 30 COMMENT '质押天数',
  `cancel_fee` decimal(4, 3) NOT NULL DEFAULT 0.000 COMMENT '提前取消扣费比例 (0~1)',
  `status` tinyint(1) NOT NULL DEFAULT 1 COMMENT '状态：1启用 0禁用',
  `addtime` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '添加时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_category`(`category_id`) USING BTREE,
  INDEX `idx_status`(`status`) USING BTREE,
  CONSTRAINT `fk_zhiya_config_category` FOREIGN KEY (`category_id`) REFERENCES `qingka_wangke_fenlei` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE = InnoDB AUTO_INCREMENT = 12 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '质押配置表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for qingka_wangke_zhiya_records
-- ----------------------------
DROP TABLE IF EXISTS `qingka_wangke_zhiya_records`;
CREATE TABLE `qingka_wangke_zhiya_records`  (
  `id` int(11) NOT NULL AUTO_INCREMENT COMMENT '记录ID',
  `uid` int(11) NOT NULL COMMENT '用户ID',
  `config_id` int(11) NOT NULL COMMENT '质押配置ID',
  `money` decimal(10, 2) NOT NULL COMMENT '质押金额快照',
  `status` tinyint(1) NOT NULL DEFAULT 1 COMMENT '状态：0已到期 1生效中 2已取消',
  `addtime` datetime NOT NULL COMMENT '质押时间',
  `endtime` datetime NOT NULL COMMENT '到期时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_uid`(`uid`) USING BTREE,
  INDEX `idx_config`(`config_id`) USING BTREE,
  INDEX `idx_status`(`status`) USING BTREE,
  INDEX `idx_endtime`(`endtime`) USING BTREE,
  CONSTRAINT `fk_zhiya_records_config` FOREIGN KEY (`config_id`) REFERENCES `qingka_wangke_zhiya_config` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_zhiya_records_user` FOREIGN KEY (`uid`) REFERENCES `qingka_wangke_user` (`uid`) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE = InnoDB AUTO_INCREMENT = 19 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '质押记录表' ROW_FORMAT = DYNAMIC;

SET FOREIGN_KEY_CHECKS = 1;
