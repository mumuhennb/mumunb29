SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- LWXD menu seed (idempotent)
-- Target tree:
-- /lwxd
--   - /lwxd/yylw
--   - /lwxd/adzs
--   - /lwxd/zwlw
-- Cleanup:
--   - remove deprecated /lwxd/tbslw menu and related grants

SET @lwxd_id := (
  SELECT id FROM qingka_wangke_menus WHERE auth_code = 'Lwxd' ORDER BY id ASC LIMIT 1
);

INSERT INTO qingka_wangke_menus
  (pid, name, type, path, component, redirect, auth_code, status, sort, meta, permission_mode, created_at, updated_at)
SELECT
  0,
  'Lwxd',
  'catalog',
  '/lwxd',
  '/index/index',
  NULL,
  'Lwxd',
  1,
  24,
  '{"icon":"ri:file-paper-2-line","title":"\u8bba\u6587\u4e0b\u5355","permission":{"buttons":[],"modules":[]}}',
  'none',
  NOW(),
  NOW()
WHERE @lwxd_id IS NULL;

SET @lwxd_id := (
  SELECT id FROM qingka_wangke_menus WHERE auth_code = 'Lwxd' ORDER BY id ASC LIMIT 1
);

UPDATE qingka_wangke_menus
SET
  pid = 0,
  name = 'Lwxd',
  type = 'catalog',
  path = '/lwxd',
  component = '/index/index',
  redirect = NULL,
  auth_code = 'Lwxd',
  status = 1,
  sort = 24,
  meta = '{"icon":"ri:file-paper-2-line","title":"\u8bba\u6587\u4e0b\u5355","permission":{"buttons":[],"modules":[]}}',
  permission_mode = 'none',
  updated_at = NOW()
WHERE id = @lwxd_id;

SET @yylw_id := (
  SELECT id FROM qingka_wangke_menus WHERE auth_code = 'Yylw' ORDER BY id ASC LIMIT 1
);

INSERT INTO qingka_wangke_menus
  (pid, name, type, path, component, redirect, auth_code, status, sort, meta, permission_mode, created_at, updated_at)
SELECT
  @lwxd_id,
  'LwxdYylw',
  'menu',
  'yylw',
  '/lwxd/yylw',
  NULL,
  'Yylw',
  1,
  1,
  '{"icon":"ri:file-text-line","title":"\u4f18\u4f18\u8bba\u6587","permission":{"buttons":[],"modules":[]}}',
  'none',
  NOW(),
  NOW()
WHERE @yylw_id IS NULL;

SET @yylw_id := (
  SELECT id FROM qingka_wangke_menus WHERE auth_code = 'Yylw' ORDER BY id ASC LIMIT 1
);

UPDATE qingka_wangke_menus
SET
  pid = @lwxd_id,
  name = 'LwxdYylw',
  type = 'menu',
  path = 'yylw',
  component = '/lwxd/yylw',
  redirect = NULL,
  auth_code = 'Yylw',
  status = 1,
  sort = 1,
  meta = '{"icon":"ri:file-text-line","title":"\u4f18\u4f18\u8bba\u6587","permission":{"buttons":[],"modules":[]}}',
  permission_mode = 'none',
  updated_at = NOW()
WHERE id = @yylw_id;

SET @adzs_id := (
  SELECT id FROM qingka_wangke_menus WHERE auth_code = 'Adzs' ORDER BY id ASC LIMIT 1
);

INSERT INTO qingka_wangke_menus
  (pid, name, type, path, component, redirect, auth_code, status, sort, meta, permission_mode, created_at, updated_at)
SELECT
  @lwxd_id,
  'LwxdAdzs',
  'menu',
  'adzs',
  '/lwxd/adzs',
  NULL,
  'Adzs',
  1,
  2,
  '{"icon":"ri:robot-2-line","title":"\u7231\u70b9\u52a9\u624b","permission":{"buttons":[],"modules":[]}}',
  'none',
  NOW(),
  NOW()
WHERE @adzs_id IS NULL;

SET @adzs_id := (
  SELECT id FROM qingka_wangke_menus WHERE auth_code = 'Adzs' ORDER BY id ASC LIMIT 1
);

UPDATE qingka_wangke_menus
SET
  pid = @lwxd_id,
  name = 'LwxdAdzs',
  type = 'menu',
  path = 'adzs',
  component = '/lwxd/adzs',
  redirect = NULL,
  auth_code = 'Adzs',
  status = 1,
  sort = 2,
  meta = '{"icon":"ri:robot-2-line","title":"\u7231\u70b9\u52a9\u624b","permission":{"buttons":[],"modules":[]}}',
  permission_mode = 'none',
  updated_at = NOW()
WHERE id = @adzs_id;

SET @zwlw_id := (
  SELECT id FROM qingka_wangke_menus WHERE auth_code = 'Zwlw' ORDER BY id ASC LIMIT 1
);

INSERT INTO qingka_wangke_menus
  (pid, name, type, path, component, redirect, auth_code, status, sort, meta, permission_mode, created_at, updated_at)
SELECT
  @lwxd_id,
  'LwxdZwlw',
  'menu',
  'zwlw',
  '/lwxd/zwlw',
  NULL,
  'Zwlw',
  1,
  3,
  '{"icon":"ri:file-chart-line","title":"\u667a\u6587\u8bba\u6587","permission":{"buttons":[],"modules":[]}}',
  'none',
  NOW(),
  NOW()
WHERE @zwlw_id IS NULL;

SET @zwlw_id := (
  SELECT id FROM qingka_wangke_menus WHERE auth_code = 'Zwlw' ORDER BY id ASC LIMIT 1
);

UPDATE qingka_wangke_menus
SET
  pid = @lwxd_id,
  name = 'LwxdZwlw',
  type = 'menu',
  path = 'zwlw',
  component = '/lwxd/zwlw',
  redirect = NULL,
  auth_code = 'Zwlw',
  status = 1,
  sort = 3,
  meta = '{"icon":"ri:file-chart-line","title":"\u667a\u6587\u8bba\u6587","permission":{"buttons":[],"modules":[]}}',
  permission_mode = 'none',
  updated_at = NOW()
WHERE id = @zwlw_id;

DELETE a
FROM qingka_wangke_role_menu_auth a
JOIN qingka_wangke_menus m ON m.id = a.menu_id
WHERE m.auth_code = 'Tbslw';

DELETE FROM qingka_wangke_menus WHERE auth_code = 'Tbslw';

UPDATE qingka_wangke_menus SET status = 0, updated_at = NOW() WHERE auth_code = 'Lwxd' AND id <> @lwxd_id;
UPDATE qingka_wangke_menus SET status = 0, updated_at = NOW() WHERE auth_code = 'Yylw' AND id <> @yylw_id;
UPDATE qingka_wangke_menus SET status = 0, updated_at = NOW() WHERE auth_code = 'Adzs' AND id <> @adzs_id;
UPDATE qingka_wangke_menus SET status = 0, updated_at = NOW() WHERE auth_code = 'Zwlw' AND id <> @zwlw_id;

-- cleanup legacy nested TtqgIndex and align Qgxd/Ttqg visibility grants
DELETE a
FROM qingka_wangke_role_menu_auth a
JOIN qingka_wangke_menus m ON m.id = a.menu_id
WHERE m.auth_code = 'TtqgIndex';

DELETE FROM qingka_wangke_menus WHERE auth_code = 'TtqgIndex';

SET @qgxd_id := (
  SELECT id
  FROM qingka_wangke_menus
  WHERE auth_code = 'Qgxd'
     OR (pid = 0 AND (path = '/qgxd' OR path = 'qgxd'))
  ORDER BY (auth_code = 'Qgxd') DESC, id ASC
  LIMIT 1
);
SET @ttqg_id := (
  SELECT id FROM qingka_wangke_menus WHERE auth_code = 'Ttqg' ORDER BY id ASC LIMIT 1
);

INSERT INTO qingka_wangke_role_menu_auth
  (role_id, menu_id, grant_type, auth_mark, grant_value, status, created_at, updated_at)
SELECT
  r.id,
  m.id,
  'menu',
  'visible',
  '',
  1,
  NOW(),
  NOW()
FROM qingka_wangke_role r
JOIN qingka_wangke_menus m ON m.id IN (@lwxd_id, @yylw_id, @adzs_id, @zwlw_id, @qgxd_id, @ttqg_id)
WHERE r.role_key IN ('R_SUPER', 'R_ADMIN', 'R_USER')
  AND NOT EXISTS (
    SELECT 1
    FROM qingka_wangke_role_menu_auth a
    WHERE a.role_id = r.id
      AND a.menu_id = m.id
      AND a.grant_type = 'menu'
      AND a.auth_mark = 'visible'
  );

SET FOREIGN_KEY_CHECKS = 1;


