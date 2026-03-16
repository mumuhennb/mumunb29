-- grzx/tzsz 通知设置字段补齐脚本
-- 执行前请先备份数据库

ALTER TABLE `qingka_wangke_user`
  ADD COLUMN IF NOT EXISTS `user_settings` JSON NULL COMMENT '用户通知设置JSON';

ALTER TABLE `qingka_wangke_user`
  ADD COLUMN IF NOT EXISTS `tg_bot_token` VARCHAR(255) NULL COMMENT 'TG Bot Token';

ALTER TABLE `qingka_wangke_user`
  ADD COLUMN IF NOT EXISTS `tg_chat_id` VARCHAR(255) NULL COMMENT 'TG Chat ID';
