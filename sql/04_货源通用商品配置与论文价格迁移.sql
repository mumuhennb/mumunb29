-- 04_huoyuan_goods_pz_unify_and_pre_migrate.sql
-- Purpose:
-- 1) Ensure qingka_wangke_huoyuan.goods_pz exists
-- 2) Migrate daka_goods_pz -> goods_pz once
-- 3) Migrate legacy xiadan_pz paper configs to goods_pz when missing
-- 4) Full paper migration + old-table cleanup is handled by 05 script

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- 1) ensure goods_pz column exists
SET @goods_col_exists := (
  SELECT COUNT(1)
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'qingka_wangke_huoyuan'
    AND COLUMN_NAME = 'goods_pz'
);
SET @sql_add_goods_col := IF(
  @goods_col_exists = 0,
  'ALTER TABLE qingka_wangke_huoyuan ADD COLUMN goods_pz JSON NULL AFTER qiehuanxiangmu_pz',
  'SELECT 1'
);
PREPARE stmt_add_goods_col FROM @sql_add_goods_col;
EXECUTE stmt_add_goods_col;
DEALLOCATE PREPARE stmt_add_goods_col;

-- 2) migrate daka_goods_pz -> goods_pz if goods_pz is empty/non-object
SET @legacy_daka_col_exists := (
  SELECT COUNT(1)
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'qingka_wangke_huoyuan'
    AND COLUMN_NAME = 'daka_goods_pz'
);
SET @sql_migrate_daka := IF(
  @legacy_daka_col_exists > 0,
  'UPDATE qingka_wangke_huoyuan
   SET goods_pz = daka_goods_pz
   WHERE daka_goods_pz IS NOT NULL
     AND (
       goods_pz IS NULL
       OR JSON_TYPE(goods_pz) <> ''ARRAY''
       OR JSON_LENGTH(goods_pz) = 0
     )',
  'SELECT 1'
);
PREPARE stmt_migrate_daka FROM @sql_migrate_daka;
EXECUTE stmt_migrate_daka;
DEALLOCATE PREPARE stmt_migrate_daka;

-- 3) migrate legacy paper config key from xiadan_pz -> goods_pz when missing
UPDATE qingka_wangke_huoyuan
SET goods_pz = JSON_SET(
  CASE WHEN goods_pz IS NOT NULL AND JSON_TYPE(goods_pz) = 'OBJECT' THEN goods_pz ELSE JSON_OBJECT() END,
  '$.adzs_service_config',
  JSON_EXTRACT(xiadan_pz, '$.adzs_service_config')
)
WHERE LOWER(TRIM(IFNULL(pt, ''))) IN ('adzs', 'adlw', 'aidian')
  AND xiadan_pz IS NOT NULL
  AND JSON_EXTRACT(xiadan_pz, '$.adzs_service_config') IS NOT NULL
  AND (
    JSON_EXTRACT(CASE WHEN goods_pz IS NOT NULL AND JSON_TYPE(goods_pz) = 'OBJECT' THEN goods_pz ELSE JSON_OBJECT() END, '$.adzs_service_config') IS NULL
    OR JSON_LENGTH(JSON_EXTRACT(CASE WHEN goods_pz IS NOT NULL AND JSON_TYPE(goods_pz) = 'OBJECT' THEN goods_pz ELSE JSON_OBJECT() END, '$.adzs_service_config')) = 0
  );

UPDATE qingka_wangke_huoyuan
SET goods_pz = JSON_SET(
  CASE WHEN goods_pz IS NOT NULL AND JSON_TYPE(goods_pz) = 'OBJECT' THEN goods_pz ELSE JSON_OBJECT() END,
  '$.zwlw_service_config',
  JSON_EXTRACT(xiadan_pz, '$.zwlw_service_config')
)
WHERE LOWER(TRIM(IFNULL(pt, ''))) IN ('zwlw', 'zhiwen')
  AND xiadan_pz IS NOT NULL
  AND JSON_EXTRACT(xiadan_pz, '$.zwlw_service_config') IS NOT NULL
  AND (
    JSON_EXTRACT(CASE WHEN goods_pz IS NOT NULL AND JSON_TYPE(goods_pz) = 'OBJECT' THEN goods_pz ELSE JSON_OBJECT() END, '$.zwlw_service_config') IS NULL
    OR JSON_LENGTH(JSON_EXTRACT(CASE WHEN goods_pz IS NOT NULL AND JSON_TYPE(goods_pz) = 'OBJECT' THEN goods_pz ELSE JSON_OBJECT() END, '$.zwlw_service_config')) = 0
  );

-- 4) drop daka_goods_pz after migration
SET @sql_drop_daka_col := IF(
  @legacy_daka_col_exists > 0,
  'ALTER TABLE qingka_wangke_huoyuan DROP COLUMN daka_goods_pz',
  'SELECT 1'
);
PREPARE stmt_drop_daka_col FROM @sql_drop_daka_col;
EXECUTE stmt_drop_daka_col;
DEALLOCATE PREPARE stmt_drop_daka_col;

-- 5) quick check
SELECT hid, pt, biz_category, JSON_EXTRACT(goods_pz, '$.adzs_service_config') AS adzs_service_config
FROM qingka_wangke_huoyuan
WHERE LOWER(TRIM(IFNULL(pt, ''))) IN ('adzs', 'adlw', 'aidian')
ORDER BY hid DESC
LIMIT 5;

SELECT hid, pt, biz_category, JSON_EXTRACT(goods_pz, '$.zwlw_service_config') AS zwlw_service_config
FROM qingka_wangke_huoyuan
WHERE LOWER(TRIM(IFNULL(pt, ''))) IN ('zwlw', 'zhiwen')
ORDER BY hid DESC
LIMIT 5;

SET FOREIGN_KEY_CHECKS = 1;
