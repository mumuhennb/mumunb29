/*
 qingka_wangke_menus 77条映射适配 + 清理脚本
 生成日期：2026-03-10
 作用：
 1) 按“菜单→路由→组件→后端目录映射表”更新菜单 path/component；
 2) 仅保留映射表中的 77 条菜单；
 3) 清理未保留菜单对应的 role_menu_auth 授权记录。
*/

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;
START TRANSACTION;

-- 可选备份（建议保留）
CREATE TABLE IF NOT EXISTS `qingka_wangke_menus_bak_20260310` LIKE `qingka_wangke_menus`;
INSERT IGNORE INTO `qingka_wangke_menus_bak_20260310` SELECT * FROM `qingka_wangke_menus`;

DROP TEMPORARY TABLE IF EXISTS `tmp_menu_map_20260310`;
CREATE TEMPORARY TABLE `tmp_menu_map_20260310` (
  `id` int(11) NOT NULL,
  `new_path` varchar(255) NOT NULL,
  `new_component` varchar(255) NULL,
  `new_auth_code` varchar(255) NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT INTO `tmp_menu_map_20260310` (`id`, `new_path`, `new_component`, `new_auth_code`) VALUES
(1, '/ybp', '/index/index', 'Ybp'),
(2, 'gzt', '/ybp/gzt', 'Gzt'),
(3, 'fxy', '/ybp/fxy', 'Fxy'),
(4, 'dzsw', '/ybp/dzsw', 'Dzsw'),
(39, '/xtgl', '/index/index', 'Xtgl'),
(40, 'yhgl', '/xtgl/jcpz/yhgl', 'Yhgl'),
(41, 'jsgl', '/xtgl/yhpz/jsgl', 'Jsgl'),
(42, 'yhzx', '/xtgl/yhzx', 'Yhzx'),
(43, 'cdgl', '/xtgl/jcpz/cdgl', 'Cdgl'),
(69, 'ssgg', '/ybp/ssgg', 'Ssgg'),
(78, '/wkgl', '/index/index', 'Wkgl'),
(79, 'ljxd', '/wkgl/ljxd', 'Ljxd'),
(80, 'jcpz', '/index/index', 'Jcpz'),
(81, 'sppz', '/index/index', 'Sppz'),
(82, 'yhpz', '/index/index', 'Yhpz'),
(83, 'zjgl', '/index/index', 'Zjgl'),
(84, 'zypz', '/index/index', 'Zypz'),
(85, 'hdpz', '/index/index', 'Hdpz'),
(86, 'sjtj', '/index/index', 'Sjtj'),
(87, 'xtxx', '/index/index', 'Xtxx'),
(88, 'wzsz', '/xtgl/jcpz/wzsz', 'Wzsz'),
(89, 'bzpz', '/xtgl/jcpz/bzpz', 'Bzpz'),
(90, 'ssgg', '/xtgl/jcpz/ssgg', 'Ssgg'),
(91, 'hypz', '/xtgl/sppz/hypz', 'Hypz'),
(92, 'hyjk', '/xtgl/sppz/hyjk', 'Hyjk'),
(93, 'flsz', '/xtgl/sppz/flsz', 'Flsz'),
(94, 'spsz', '/xtgl/sppz/spsz', 'Spsz'),
(95, 'yjdj', '/xtgl/sppz/yjdj', 'Yjdj'),
(96, 'djsz', '/xtgl/yhpz/djsz', 'Djsz'),
(97, 'mjsz', '/xtgl/zjgl/mjsz', 'Mjsz'),
(98, 'kmgl', '/xtgl/zjgl/kmgl', 'Kmgl'),
(99, 'czjl', '/xtgl/zjgl/czjl', 'Czjl'),
(100, 'zypz', '/xtgl/zypz/zypz', 'Zypz'),
(101, 'zygl', '/xtgl/zypz/zygl', 'Zygl'),
(102, 'hdpz', '/xtgl/hdpz/hdpz', 'Hdpz'),
(103, 'hdgl2', '/xtgl/hdpz/hdgl2', 'Hdgl2'),
(104, 'sjtj', '/xtgl/sjtj/sjtj', 'Sjtj'),
(105, 'xhz', '/xtgl/sjtj/xhz', 'Xhz'),
(107, 'phb', '/xtgl/sjtj/phb', 'Phb'),
(108, 'btxt', '/xtgl/xtxx/btxt', 'Btxt'),
(109, 'btrw', '/xtgl/xtxx/btrw', 'Btrw'),
(110, 'btzy', '/xtgl/xtxx/btzy', 'Btzy'),
(111, 'xsxd', '/wkgl/xsxd', 'Xsxd'),
(113, 'dnxd', '/wkgl/dnxd', 'Dnxd'),
(114, 'sjxd', '/wkgl/sjxd', 'Sjxd'),
(115, 'wctj', '/wkgl/wctj', 'Wctj'),
(116, 'kcdb', '/wkgl/kcdb', 'Kcdb'),
(117, '/pbyd', '/index/index', 'Pbyd'),
(118, 'lp', '/pbyd/lp', 'Lp'),
(119, 'keep', '/pbyd/keep', 'Keep'),
(120, 'youma', '/pbyd/youma', 'Youma'),
(121, 'yyd', '/pbyd/yyd', 'Yyd'),
(122, '/sxdk', '/index/index', 'Sxdk'),
(123, 'appui', '/sxdk/appui', 'Appui'),
(124, '/sxgz', '/index/index', 'Sxgz'),
(125, 'gzxd', '/sxgz/gzxd', 'Gzxd'),
(126, '/ddlb', '/ddlb', 'Ddlb'),
(127, '/grzx', '/index/index', 'Grzx'),
(128, 'grzy', '/grzx/grzy', 'Grzy'),
(129, 'wdjg', '/grzx/wdjg', 'Wdjg'),
(130, 'dlgl', '/grzx/dlgl', 'Dlgl'),
(131, 'zxcz', '/grzx/zxcz', 'Zxcz'),
(132, 'czrz', '/grzx/czrz', 'Czrz'),
(133, 'zysq', '/grzx/zysq', 'Zysq'),
(134, 'tzsz', '/grzx/tzsz', 'Tzsz'),
(135, '/djbz', '/index/index', 'Djbz'),
(136, 'djwd', '/djbz/djwd', 'Djwd'),
(137, 'ddfk', '/djbz/ddfk', 'Ddfk'),
(138, 'bzzx', '/djbz/bzzx', 'Bzzx'),
(139, 'xlph', '/djbz/xlph', 'Xlph'),
(144, 'wkkg', '/xtgl/sppz/wkkg', 'Wkkg'),
(145, 'hdgl', '/xtgl/hdpz/hdgl', 'Hdgl'),
(146, 'rbrb', '/xtgl/sjtj/rbrb', 'Rbrb'),
(147, 'tdzh', '/xtgl/tzpz/tdzh', 'Tdzh'),
(148, 'fszx', '/xtgl/tzpz/fszx', 'Fszx'),
(149, 'tzpz', '/index/index', 'Tzpz'),
(150, 'dsrw', '/xtgl/jcpz/dsrw', 'Dsrw');

-- 1) 更新 77 条菜单映射
UPDATE `qingka_wangke_menus` m
JOIN `tmp_menu_map_20260310` t ON t.id = m.id
SET
  m.`path` = t.`new_path`,
  m.`component` = t.`new_component`,
  m.`auth_code` = IFNULL(NULLIF(m.`auth_code`, ''), t.`new_auth_code`),
  m.`updated_at` = NOW();

-- 2) 先清理授权表中的无用菜单授权
DELETE FROM qingka_wangke_role_menu_auth WHERE menu_id NOT IN (1, 2, 3, 4, 39, 40, 41, 42, 43, 69, 78, 79, 80, 81, 82, 83, 84, 85, 86, 87, 88, 89, 90, 91, 92, 93, 94, 95, 96, 97, 98, 99, 100, 101, 102, 103, 104, 105, 107, 108, 109, 110, 111, 113, 114, 115, 116, 117, 118, 119, 120, 121, 122, 123, 124, 125, 126, 127, 128, 129, 130, 131, 132, 133, 134, 135, 136, 137, 138, 139, 144, 145, 146, 147, 148, 149, 150);

-- 3) 删除未在 77 条映射中的菜单
DELETE FROM qingka_wangke_menus WHERE id NOT IN (1, 2, 3, 4, 39, 40, 41, 42, 43, 69, 78, 79, 80, 81, 82, 83, 84, 85, 86, 87, 88, 89, 90, 91, 92, 93, 94, 95, 96, 97, 98, 99, 100, 101, 102, 103, 104, 105, 107, 108, 109, 110, 111, 113, 114, 115, 116, 117, 118, 119, 120, 121, 122, 123, 124, 125, 126, 127, 128, 129, 130, 131, 132, 133, 134, 135, 136, 137, 138, 139, 144, 145, 146, 147, 148, 149, 150);

COMMIT;
SET FOREIGN_KEY_CHECKS = 1;
