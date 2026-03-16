-- 工单优先级英文 -> 中文
-- 执行前请确认数据库为 MySQL 5.7+/8.0，且表名为 qingka_wangke_gongdan

ALTER TABLE `qingka_wangke_gongdan`
  MODIFY COLUMN `priority` ENUM('低','普通','高','紧急')
  NOT NULL DEFAULT '普通'
  COMMENT '优先级：低/普通/高/紧急';

-- 兼容历史数据（旧值）
UPDATE `qingka_wangke_gongdan`
SET `priority` = CASE
  WHEN `priority` = 'low' THEN '低'
  WHEN `priority` = 'normal' THEN '普通'
  WHEN `priority` = 'high' THEN '高'
  WHEN `priority` = 'urgent' THEN '紧急'
  ELSE IFNULL(NULLIF(`priority`, ''), '普通')
END;
