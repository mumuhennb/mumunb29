/*
  新增菜单：网课管理 -> 在线商城（/wkgl/zxsc）
  日期：2026-03-15
  说明：
  1) 可重复执行（已存在则更新）
  2) 自动授权给 R_SUPER / R_ADMIN 的菜单可见权限
*/

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;
START TRANSACTION;

-- 1) 查找 wkgl 父菜单
SET @wkgl_menu_id := (
  SELECT id
  FROM qingka_wangke_menus
  WHERE path = '/wkgl'
  ORDER BY id ASC
  LIMIT 1
);

-- 2) 查找已存在的 zxsc 子菜单（存在则复用 ID）
SET @zxsc_menu_id := (
  SELECT id
  FROM qingka_wangke_menus
  WHERE pid = @wkgl_menu_id AND path = 'zxsc'
  ORDER BY id ASC
  LIMIT 1
);

-- 3) 生成菜单ID/排序
SET @menu_id := IFNULL(@zxsc_menu_id, (SELECT IFNULL(MAX(id), 0) + 1 FROM qingka_wangke_menus));
SET @menu_sort := IFNULL(
  (SELECT sort FROM qingka_wangke_menus WHERE id = @zxsc_menu_id LIMIT 1),
  (SELECT IFNULL(MAX(sort), 0) + 1 FROM qingka_wangke_menus WHERE pid = @wkgl_menu_id)
);

-- 4) 新增或更新菜单（仅当 wkgl 存在时执行）
INSERT INTO qingka_wangke_menus (
  id, pid, name, type, path, component, redirect, auth_code,
  status, sort, meta, permission_mode, created_at, updated_at
)
SELECT
  @menu_id,
  @wkgl_menu_id,
  'Zxsc',
  'menu',
  'zxsc',
  '/wkgl/zxsc',
  NULL,
  'Zxsc',
  1,
  @menu_sort,
  '{"icon":"ri:store-2-line","title":"在线商城","keepAlive":true,"permission":{"buttons":[],"modules":[]}}',
  'none',
  NOW(),
  NOW()
FROM DUAL
WHERE @wkgl_menu_id IS NOT NULL
ON DUPLICATE KEY UPDATE
  pid = VALUES(pid),
  name = VALUES(name),
  type = VALUES(type),
  path = VALUES(path),
  component = VALUES(component),
  redirect = VALUES(redirect),
  auth_code = VALUES(auth_code),
  status = VALUES(status),
  sort = VALUES(sort),
  meta = VALUES(meta),
  permission_mode = VALUES(permission_mode),
  updated_at = VALUES(updated_at);

-- 5) 授权：R_SUPER / R_ADMIN 可见
INSERT INTO qingka_wangke_role_menu_auth (
  role_id, menu_id, grant_type, auth_mark, grant_value, status, created_at, updated_at
)
SELECT
  r.id,
  @menu_id,
  'menu',
  'visible',
  NULL,
  1,
  NOW(),
  NOW()
FROM qingka_wangke_role r
WHERE r.role_key IN ('R_SUPER', 'R_ADMIN')
  AND @wkgl_menu_id IS NOT NULL
ON DUPLICATE KEY UPDATE
  grant_value = VALUES(grant_value),
  status = VALUES(status),
  updated_at = VALUES(updated_at);

COMMIT;
SET FOREIGN_KEY_CHECKS = 1;
