/*
  LWXD/YYLW - hypz source alignment
  Date: 2026-04-04
  Goal:
  1) normalize paper category for yylw/youyou rows
  2) create index for strict picking (pt + biz_category + status + hid/id)
*/

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

START TRANSACTION;

-- normalize paper category for yylw/youyou
UPDATE qingka_wangke_huoyuan
SET biz_category = 'lunwen'
WHERE LOWER(TRIM(COALESCE(pt, ''))) IN ('yylw', 'youyou')
  AND LOWER(TRIM(COALESCE(biz_category, ''))) <> 'lunwen';

COMMIT;

-- create index if columns/index condition matches
SET @has_pt := (
  SELECT COUNT(1)
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'qingka_wangke_huoyuan'
    AND COLUMN_NAME = 'pt'
);

SET @has_biz := (
  SELECT COUNT(1)
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'qingka_wangke_huoyuan'
    AND COLUMN_NAME = 'biz_category'
);

SET @has_status := (
  SELECT COUNT(1)
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'qingka_wangke_huoyuan'
    AND COLUMN_NAME = 'status'
);

SET @has_hid := (
  SELECT COUNT(1)
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'qingka_wangke_huoyuan'
    AND COLUMN_NAME = 'hid'
);

SET @has_id := (
  SELECT COUNT(1)
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'qingka_wangke_huoyuan'
    AND COLUMN_NAME = 'id'
);

SET @idx_exists := (
  SELECT COUNT(1)
  FROM information_schema.statistics
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'qingka_wangke_huoyuan'
    AND INDEX_NAME = 'idx_hypz_yylw_pick'
);

SET @sql_stmt := CASE
  WHEN @has_pt = 1 AND @has_biz = 1 AND @has_status = 1 AND @has_hid = 1 AND @idx_exists = 0 THEN
    'CREATE INDEX idx_hypz_yylw_pick ON qingka_wangke_huoyuan (pt, biz_category, status, hid)'
  WHEN @has_pt = 1 AND @has_biz = 1 AND @has_status = 1 AND @has_id = 1 AND @idx_exists = 0 THEN
    'CREATE INDEX idx_hypz_yylw_pick ON qingka_wangke_huoyuan (pt, biz_category, status, id)'
  ELSE
    'SELECT ''skip create idx_hypz_yylw_pick'''
END;

PREPARE stmt FROM @sql_stmt;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- verification (dynamic latest column: hid -> id -> 0)
SET @latest_col := CASE
  WHEN @has_hid = 1 THEN 'hid'
  WHEN @has_id = 1 THEN 'id'
  ELSE '0'
END;

SET @verify_sql := CONCAT(
  'SELECT ',
  'COALESCE(LOWER(TRIM(pt)), '''') AS pt, ',
  'COALESCE(LOWER(TRIM(biz_category)), '''') AS biz_category, ',
  'COALESCE(TRIM(status), '''') AS status, ',
  'COUNT(*) AS cnt, ',
  'MAX(', @latest_col, ') AS latest_order ',
  'FROM qingka_wangke_huoyuan ',
  'WHERE LOWER(TRIM(COALESCE(pt, ''''))) IN (''yylw'', ''youyou'') ',
  'GROUP BY COALESCE(LOWER(TRIM(pt)), ''''), COALESCE(LOWER(TRIM(biz_category)), ''''), COALESCE(TRIM(status), '''') ',
  'ORDER BY latest_order DESC'
);

PREPARE verify_stmt FROM @verify_sql;
EXECUTE verify_stmt;
DEALLOCATE PREPARE verify_stmt;

SET FOREIGN_KEY_CHECKS = 1;
