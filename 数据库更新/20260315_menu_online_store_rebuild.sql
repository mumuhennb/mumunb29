/*
  菜单调整：移除旧在线商城，重建网课管理-在线商城目录及子菜单，新增资金管理-提现审核
  适用：MySQL 5.7
*/

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- 基础ID定位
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

-- ----------------------------
-- 1) 清理旧“在线商城”菜单（旧结构：/wkgl 下单个 zxsc 菜单）
-- ----------------------------
SET @wkgl_id := (
  SELECT id FROM qingka_wangke_menus
  WHERE path = '/wkgl' AND type = 'catalog'
  ORDER BY id ASC LIMIT 1
);

SET @old_single_id := (
  SELECT id FROM qingka_wangke_menus
  WHERE pid = @wkgl_id AND path = 'zxsc' AND type = 'menu'
  ORDER BY id DESC LIMIT 1
);

DELETE FROM qingka_wangke_role_menu_auth
WHERE menu_id = @old_single_id;

DELETE FROM qingka_wangke_menus
WHERE id = @old_single_id;

-- ----------------------------
-- 2) 清理可能已存在的“在线商城目录”旧残留（若之前执行过本脚本）
-- ----------------------------
SET @old_catalog_id := (
  SELECT id FROM qingka_wangke_menus
  WHERE pid = @wkgl_id AND path = 'scgl' AND type = 'catalog'
  ORDER BY id DESC LIMIT 1
);

DELETE r
FROM qingka_wangke_role_menu_auth r
JOIN qingka_wangke_menus m ON m.id = r.menu_id
WHERE m.pid = @old_catalog_id;

DELETE FROM qingka_wangke_role_menu_auth
WHERE menu_id = @old_catalog_id;

DELETE FROM qingka_wangke_menus
WHERE pid = @old_catalog_id;

DELETE FROM qingka_wangke_menus
WHERE id = @old_catalog_id;

SET @old_catalog_id2 := (
  SELECT id FROM qingka_wangke_menus
  WHERE pid = @wkgl_id AND path = 'zxcz' AND type = 'catalog'
  ORDER BY id DESC LIMIT 1
);

DELETE r
FROM qingka_wangke_role_menu_auth r
JOIN qingka_wangke_menus m ON m.id = r.menu_id
WHERE m.pid = @old_catalog_id2;

DELETE FROM qingka_wangke_role_menu_auth
WHERE menu_id = @old_catalog_id2;

DELETE FROM qingka_wangke_menus
WHERE pid = @old_catalog_id2;

DELETE FROM qingka_wangke_menus
WHERE id = @old_catalog_id2;

-- ----------------------------
-- 3) 新增一级目录：在线商城（目录）
-- ----------------------------
INSERT INTO qingka_wangke_menus
(pid, name, type, path, component, redirect, auth_code, status, sort, meta, permission_mode, created_at, updated_at)
SELECT
  0,
  'Zxcz',
  'catalog',
  '/zxcz',
  '/index/index',
  NULL,
  'Zxcz',
  1,
  4,
  '{"icon":"ri:store-2-line","title":"在线商城","keepAlive":false}',
  'none',
  NOW(),
  NOW()
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM qingka_wangke_menus WHERE pid = 0 AND path = '/zxcz' AND type = 'catalog'
  );

SET @scgl_id := (
  SELECT id FROM qingka_wangke_menus
  WHERE pid = 0 AND path = '/zxcz' AND type = 'catalog'
  ORDER BY id DESC LIMIT 1
);

-- 子菜单1：在线商城
INSERT INTO qingka_wangke_menus
(pid, name, type, path, component, redirect, auth_code, status, sort, meta, permission_mode, created_at, updated_at)
SELECT
  @scgl_id,
  'Zxsc',
  'menu',
  'zxsc',
  '/zxcz/zxsc',
  NULL,
  'Zxsc',
  1,
  1,
  '{"icon":"ri:store-line","title":"在线商城","keepAlive":false}',
  'none',
  NOW(),
  NOW()
FROM DUAL
WHERE @scgl_id IS NOT NULL
  AND NOT EXISTS (
    SELECT 1 FROM qingka_wangke_menus WHERE pid = @scgl_id AND path = 'zxsc' AND type = 'menu'
  );

-- 子菜单2：商品分类
INSERT INTO qingka_wangke_menus
(pid, name, type, path, component, redirect, auth_code, status, sort, meta, permission_mode, created_at, updated_at)
SELECT
  @scgl_id,
  'Spfl',
  'menu',
  'spfl',
  '/zxcz/spfl',
  NULL,
  'Spfl',
  1,
  2,
  '{"icon":"ri:list-check-2","title":"商品分类","keepAlive":false}',
  'none',
  NOW(),
  NOW()
FROM DUAL
WHERE @scgl_id IS NOT NULL
  AND NOT EXISTS (
    SELECT 1 FROM qingka_wangke_menus WHERE pid = @scgl_id AND path = 'spfl' AND type = 'menu'
  );

-- 子菜单3：商城记录
INSERT INTO qingka_wangke_menus
(pid, name, type, path, component, redirect, auth_code, status, sort, meta, permission_mode, created_at, updated_at)
SELECT
  @scgl_id,
  'Scjl',
  'menu',
  'scjl',
  '/zxcz/scjl',
  NULL,
  'Scjl',
  1,
  3,
  '{"icon":"ri:file-list-3-line","title":"商城记录","keepAlive":false}',
  'none',
  NOW(),
  NOW()
FROM DUAL
WHERE @scgl_id IS NOT NULL
  AND NOT EXISTS (
    SELECT 1 FROM qingka_wangke_menus WHERE pid = @scgl_id AND path = 'scjl' AND type = 'menu'
  );

-- ----------------------------
-- 4) 新增菜单：资金管理 -> 提现审核（放在充值记录同级）
-- ----------------------------
INSERT INTO qingka_wangke_menus
(pid, name, type, path, component, redirect, auth_code, status, sort, meta, permission_mode, created_at, updated_at)
SELECT
  @zjgl_id,
  'Txsh',
  'menu',
  'txsh',
  '/xtgl/zjgl/txsh',
  NULL,
  'Txsh',
  1,
  4,
  '{"icon":"ri:bank-card-line","title":"提现审核","keepAlive":false}',
  'none',
  NOW(),
  NOW()
FROM DUAL
WHERE @zjgl_id IS NOT NULL
  AND NOT EXISTS (
    SELECT 1 FROM qingka_wangke_menus WHERE pid = @zjgl_id AND path = 'txsh' AND type = 'menu'
  );

-- ----------------------------
-- 5) 分配可见权限（超级管理员/管理员）
-- ----------------------------
SET @menu_scgl := (
  SELECT id FROM qingka_wangke_menus WHERE pid = 0 AND path = '/zxcz' AND type = 'catalog' ORDER BY id DESC LIMIT 1
);
SET @menu_zxsc := (
  SELECT id FROM qingka_wangke_menus WHERE pid = @menu_scgl AND path = 'zxsc' AND type = 'menu' ORDER BY id DESC LIMIT 1
);
SET @menu_spfl := (
  SELECT id FROM qingka_wangke_menus WHERE pid = @menu_scgl AND path = 'spfl' AND type = 'menu' ORDER BY id DESC LIMIT 1
);
SET @menu_scjl := (
  SELECT id FROM qingka_wangke_menus WHERE pid = @menu_scgl AND path = 'scjl' AND type = 'menu' ORDER BY id DESC LIMIT 1
);
SET @menu_txsh := (
  SELECT id FROM qingka_wangke_menus WHERE pid = @zjgl_id AND path = 'txsh' AND type = 'menu' ORDER BY id DESC LIMIT 1
);

INSERT IGNORE INTO qingka_wangke_role_menu_auth
(role_id, menu_id, grant_type, auth_mark, grant_value, status, created_at, updated_at)
SELECT 34, @menu_scgl, 'menu', 'visible', '', 1, NOW(), NOW() FROM DUAL WHERE @menu_scgl IS NOT NULL;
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
SELECT 35, @menu_scgl, 'menu', 'visible', '', 1, NOW(), NOW() FROM DUAL WHERE @menu_scgl IS NOT NULL;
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
