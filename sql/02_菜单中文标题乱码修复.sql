SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- Safe Chinese text literals via UTF-8 hex (avoids editor/terminal encoding issues)
SET @title_lwxd := CONVERT(0xE8AEBAE69687E4B88BE58D95 USING utf8mb4); -- 论文下单
SET @title_yylw := CONVERT(0xE4BC98E4BC98E8AEBAE69687 USING utf8mb4); -- 优优论文
SET @title_adzs := CONVERT(0xE788B1E782B9E58AA9E6898B USING utf8mb4); -- 爱点助手
SET @title_zwlw := CONVERT(0xE699BAE69687E8AEBAE69687 USING utf8mb4); -- 智文论文
SET @title_qgxd := CONVERT(0xE5BCBAE59BBDE4B88BE58D95 USING utf8mb4); -- 强国下单
SET @title_ttqg := CONVERT(0xE59BBEE59BBEE5BCBAE59BBD USING utf8mb4); -- 图图强国

-- Ensure Qgxd root id
SET @qgxd_id := (
  SELECT id
  FROM qingka_wangke_menus
  WHERE auth_code = 'Qgxd'
     OR (pid = 0 AND (path = '/qgxd' OR path = 'qgxd'))
  ORDER BY (auth_code = 'Qgxd') DESC, id ASC
  LIMIT 1
);

INSERT INTO qingka_wangke_menus
  (pid, name, type, path, component, redirect, auth_code, status, sort, meta, permission_mode, created_at, updated_at)
SELECT
  0,
  'Qgxd',
  'catalog',
  '/qgxd',
  '/index/index',
  NULL,
  'Qgxd',
  1,
  5,
  '{"title":"Qgxd","icon":"ri:government-line","permission":{"buttons":[],"modules":[]}}',
  'none',
  NOW(),
  NOW()
WHERE @qgxd_id IS NULL;

SET @qgxd_id := (
  SELECT id
  FROM qingka_wangke_menus
  WHERE auth_code = 'Qgxd'
     OR (pid = 0 AND (path = '/qgxd' OR path = 'qgxd'))
  ORDER BY (auth_code = 'Qgxd') DESC, id ASC
  LIMIT 1
);

-- Normalize LWXD titles
UPDATE qingka_wangke_menus
SET
  name = 'Lwxd',
  meta = CAST(
    JSON_SET(
      IF(JSON_VALID(meta), CAST(meta AS JSON), JSON_OBJECT()),
      '$.title', @title_lwxd,
      '$.icon', 'ri:file-paper-2-line',
      '$.permission', JSON_OBJECT('buttons', JSON_ARRAY(), 'modules', JSON_ARRAY())
    ) AS CHAR CHARACTER SET utf8mb4
  )
WHERE auth_code = 'Lwxd';

UPDATE qingka_wangke_menus
SET
  name = 'LwxdYylw',
  meta = CAST(
    JSON_SET(
      IF(JSON_VALID(meta), CAST(meta AS JSON), JSON_OBJECT()),
      '$.title', @title_yylw,
      '$.icon', 'ri:file-text-line',
      '$.permission', JSON_OBJECT('buttons', JSON_ARRAY(), 'modules', JSON_ARRAY())
    ) AS CHAR CHARACTER SET utf8mb4
  )
WHERE auth_code = 'Yylw';

UPDATE qingka_wangke_menus
SET
  name = 'LwxdAdzs',
  meta = CAST(
    JSON_SET(
      IF(JSON_VALID(meta), CAST(meta AS JSON), JSON_OBJECT()),
      '$.title', @title_adzs,
      '$.icon', 'ri:robot-2-line',
      '$.permission', JSON_OBJECT('buttons', JSON_ARRAY(), 'modules', JSON_ARRAY())
    ) AS CHAR CHARACTER SET utf8mb4
  )
WHERE auth_code = 'Adzs';

UPDATE qingka_wangke_menus
SET
  name = 'LwxdZwlw',
  meta = CAST(
    JSON_SET(
      IF(JSON_VALID(meta), CAST(meta AS JSON), JSON_OBJECT()),
      '$.title', @title_zwlw,
      '$.icon', 'ri:file-chart-line',
      '$.permission', JSON_OBJECT('buttons', JSON_ARRAY(), 'modules', JSON_ARRAY())
    ) AS CHAR CHARACTER SET utf8mb4
  )
WHERE auth_code = 'Zwlw';

-- Normalize QGXD + TTQG structure/titles
UPDATE qingka_wangke_menus
SET
  pid = 0,
  name = 'Qgxd',
  type = 'catalog',
  path = '/qgxd',
  component = '/index/index',
  redirect = NULL,
  auth_code = 'Qgxd',
  sort = 5,
  status = 1,
  permission_mode = 'none',
  updated_at = NOW(),
  meta = CAST(
    JSON_SET(
      IF(JSON_VALID(meta), CAST(meta AS JSON), JSON_OBJECT()),
      '$.title', @title_qgxd,
      '$.icon', 'ri:government-line',
      '$.permission', JSON_OBJECT('buttons', JSON_ARRAY(), 'modules', JSON_ARRAY())
    ) AS CHAR CHARACTER SET utf8mb4
  )
WHERE id = @qgxd_id;

SET @ttqg_id := (
  SELECT id
  FROM qingka_wangke_menus
  WHERE auth_code = 'Ttqg'
  ORDER BY id ASC
  LIMIT 1
);

INSERT INTO qingka_wangke_menus
  (pid, name, type, path, component, redirect, auth_code, status, sort, meta, permission_mode, created_at, updated_at)
SELECT
  @qgxd_id,
  'Ttqg',
  'menu',
  'ttqg',
  '/qgxd/ttqg',
  NULL,
  'Ttqg',
  1,
  1,
  '{"title":"Ttqg","icon":"ri:flag-2-line","permission":{"buttons":[],"modules":[]}}',
  'none',
  NOW(),
  NOW()
WHERE @ttqg_id IS NULL
  AND @qgxd_id IS NOT NULL;

SET @ttqg_id := (
  SELECT id
  FROM qingka_wangke_menus
  WHERE auth_code = 'Ttqg'
  ORDER BY id ASC
  LIMIT 1
);

UPDATE qingka_wangke_menus
SET
  pid = @qgxd_id,
  name = 'Ttqg',
  type = 'menu',
  path = 'ttqg',
  component = '/qgxd/ttqg',
  redirect = NULL,
  auth_code = 'Ttqg',
  sort = 1,
  status = 1,
  permission_mode = 'none',
  updated_at = NOW(),
  meta = CAST(
    JSON_SET(
      IF(JSON_VALID(meta), CAST(meta AS JSON), JSON_OBJECT()),
      '$.title', @title_ttqg,
      '$.icon', 'ri:flag-2-line',
      '$.permission', JSON_OBJECT('buttons', JSON_ARRAY(), 'modules', JSON_ARRAY())
    ) AS CHAR CHARACTER SET utf8mb4
  )
WHERE id = @ttqg_id;

-- Cleanup legacy nested TtqgIndex
DELETE a
FROM qingka_wangke_role_menu_auth a
JOIN qingka_wangke_menus m ON m.id = a.menu_id
WHERE m.auth_code = 'TtqgIndex';

DELETE FROM qingka_wangke_menus WHERE auth_code = 'TtqgIndex';

-- Ensure visible permission grants for key menus
SET @lwxd_id := (SELECT id FROM qingka_wangke_menus WHERE auth_code = 'Lwxd' ORDER BY id ASC LIMIT 1);
SET @yylw_id := (SELECT id FROM qingka_wangke_menus WHERE auth_code = 'Yylw' ORDER BY id ASC LIMIT 1);
SET @adzs_id := (SELECT id FROM qingka_wangke_menus WHERE auth_code = 'Adzs' ORDER BY id ASC LIMIT 1);
SET @zwlw_id := (SELECT id FROM qingka_wangke_menus WHERE auth_code = 'Zwlw' ORDER BY id ASC LIMIT 1);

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
JOIN qingka_wangke_menus m
  ON m.id IN (@lwxd_id, @yylw_id, @adzs_id, @zwlw_id, @qgxd_id, @ttqg_id)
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
