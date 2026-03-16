/*
  宝塔任务管理（xtgl/xtxx/btrw）初始化 SQL
  日期：2026-03-16
  作用：
  1) 补齐宝塔配置键（bt_token / bt_panel）
  2) 确保 btrw 菜单指向新前端页面组件（非 legacy-page）
*/

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;
START TRANSACTION;

INSERT INTO `qingka_wangke_config` (`v`, `k`)
VALUES
  ('bt_token', ''),
  ('bt_panel', '')
ON DUPLICATE KEY UPDATE
  `k` = IFNULL(`k`, '');

-- 可选但建议执行：确保菜单 109（宝塔任务）使用新页面组件
UPDATE `qingka_wangke_menus`
SET
  `path` = 'btrw',
  `component` = '/xtgl/xtxx/btrw',
  `auth_code` = IFNULL(NULLIF(`auth_code`, ''), 'Btrw'),
  `status` = 1,
  `updated_at` = NOW()
WHERE `id` = 109;

COMMIT;
SET FOREIGN_KEY_CHECKS = 1;

