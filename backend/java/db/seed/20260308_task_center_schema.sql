SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- 1) 任务配置表（拼音缩写字段）
CREATE TABLE IF NOT EXISTS `qingka_wangke_rw_pz` (
  `id` bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `rwbm` varchar(64) NOT NULL COMMENT '任务编码（如：tjddbm）',
  `rwmc` varchar(64) NOT NULL COMMENT '任务名称（中文）',
  `rwlx` varchar(32) NOT NULL COMMENT '任务类型（拼音缩写，如：tjdd）',
  `sfkq` tinyint(1) NOT NULL DEFAULT 1 COMMENT '是否开启：1开0关',
  `zxzq` int(11) NOT NULL DEFAULT 60 COMMENT '执行周期（秒）',
  `plsl` int(11) NOT NULL DEFAULT 200 COMMENT '批量数量',
  `zdcs` int(11) NOT NULL DEFAULT 5 COMMENT '最大重试次数',
  `kzcs` text COMMENT '扩展参数JSON',
  `cjr` int(11) DEFAULT NULL COMMENT '创建人UID',
  `gxr` int(11) DEFAULT NULL COMMENT '更新人UID',
  `cjsj` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `gxsj` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_rwbm` (`rwbm`),
  KEY `idx_rwlx` (`rwlx`),
  KEY `idx_sfkq` (`sfkq`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='任务中心-任务配置表';

-- 2) 任务执行日志表（主日志）
CREATE TABLE IF NOT EXISTS `qingka_wangke_rw_rz` (
  `id` bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `rwbm` varchar(64) NOT NULL COMMENT '任务编码',
  `rwmc` varchar(64) NOT NULL COMMENT '任务名称',
  `rwlx` varchar(32) NOT NULL COMMENT '任务类型',
  `zt` varchar(16) NOT NULL DEFAULT 'success' COMMENT '执行状态：running/success/partial/failed/skipped',
  `clsl` int(11) NOT NULL DEFAULT 0 COMMENT '处理数量',
  `cgsl` int(11) NOT NULL DEFAULT 0 COMMENT '成功数量',
  `sbsl` int(11) NOT NULL DEFAULT 0 COMMENT '失败数量',
  `hsms` bigint(20) NOT NULL DEFAULT 0 COMMENT '耗时毫秒',
  `zxxx` varchar(500) NOT NULL DEFAULT '' COMMENT '执行信息',
  `tjdl` int(11) NOT NULL DEFAULT 0 COMMENT '提交队列长度',
  `tbdl` int(11) NOT NULL DEFAULT 0 COMMENT '同步队列长度',
  `pldl` int(11) NOT NULL DEFAULT 0 COMMENT '批量队列长度',
  `cfsj` datetime NOT NULL COMMENT '触发时间',
  `jssj` datetime DEFAULT NULL COMMENT '结束时间',
  `cflx` varchar(16) NOT NULL DEFAULT 'auto' COMMENT '触发类型：auto/manual',
  `cjr` int(11) DEFAULT NULL COMMENT '创建人UID',
  `cjsj` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_rwbm_cfsj` (`rwbm`,`cfsj`),
  KEY `idx_rwlx_cfsj` (`rwlx`,`cfsj`),
  KEY `idx_zt_cfsj` (`zt`,`cfsj`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='任务中心-执行日志表';

-- 3) 任务执行明细表（子日志）
CREATE TABLE IF NOT EXISTS `qingka_wangke_rw_rzmx` (
  `id` bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `rzid` bigint(20) unsigned NOT NULL COMMENT '执行日志ID（关联 qingka_wangke_rw_rz.id）',
  `rwbm` varchar(64) NOT NULL COMMENT '任务编码',
  `ddid` int(11) DEFAULT NULL COMMENT '订单ID',
  `mxzt` varchar(16) NOT NULL COMMENT '明细状态：success/failed/skipped/summary',
  `mxlx` varchar(32) NOT NULL DEFAULT 'other' COMMENT '明细类型：submit/sync/retry/refund/repair/summary/other',
  `nr` varchar(500) NOT NULL COMMENT '明细内容',
  `xqjson` text COMMENT '附加明细JSON',
  `cjsj` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_rzid_mxzt` (`rzid`,`mxzt`),
  KEY `idx_rzid_mxlx` (`rzid`,`mxlx`),
  KEY `idx_ddid` (`ddid`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='任务中心-执行明细表';

-- 初始化任务配置（可按需调整）
INSERT INTO `qingka_wangke_rw_pz` (`rwbm`, `rwmc`, `rwlx`, `sfkq`, `zxzq`, `plsl`, `zdcs`, `kzcs`, `cjr`, `gxr`)
VALUES
  ('tjddbm', '提交订单', 'tjdd', 1, 10, 200, 5, '{}', 1, 1),
  ('jdtbbm', '进度同步', 'jdtb', 1, 60, 500, 5, '{}', 1, 1),
  ('hytbbm', '货源同步', 'hytb', 0, 300, 100, 3, '{}', 1, 1)
ON DUPLICATE KEY UPDATE
  `rwmc` = VALUES(`rwmc`),
  `rwlx` = VALUES(`rwlx`),
  `sfkq` = VALUES(`sfkq`),
  `zxzq` = VALUES(`zxzq`),
  `plsl` = VALUES(`plsl`),
  `zdcs` = VALUES(`zdcs`),
  `kzcs` = VALUES(`kzcs`),
  `gxr` = VALUES(`gxr`);

SET FOREIGN_KEY_CHECKS = 1;
