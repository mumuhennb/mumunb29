-- 05_paper_price_unify_to_goods_pz_and_cleanup.sql
-- Purpose:
-- 1) Move paper price configs to qingka_wangke_huoyuan.goods_pz
--    - yylw_service_config
--    - zwlw_service_config
--    - adzs_service_config
-- 2) Cleanup old price tables after migration

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- =========================================================
-- 0) Ensure goods_pz column exists
-- =========================================================
SET @has_goods_pz := (
  SELECT COUNT(*)
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'qingka_wangke_huoyuan'
    AND COLUMN_NAME = 'goods_pz'
);

SET @sql_add_goods_pz := IF(
  @has_goods_pz = 0,
  'ALTER TABLE qingka_wangke_huoyuan ADD COLUMN goods_pz JSON NULL AFTER qiehuanxiangmu_pz',
  'SELECT 1'
);
PREPARE stmt_add_goods_pz FROM @sql_add_goods_pz;
EXECUTE stmt_add_goods_pz;
DEALLOCATE PREPARE stmt_add_goods_pz;

-- =========================================================
-- 1) Build yylw config from youyou_price_config (if exists)
-- =========================================================
SET @has_youyou_price_table := (
  SELECT COUNT(*)
  FROM information_schema.TABLES
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'youyou_price_config'
);

SET @YYLW_CFG_JSON := JSON_OBJECT();
SET @sql_seed_yylw := IF(
  @has_youyou_price_table > 0,
  'SELECT @YYLW_CFG_JSON := IFNULL(
     JSON_OBJECTAGG(
       LOWER(TRIM(service_type)),
       JSON_OBJECT(
         ''serviceName'', IFNULL(NULLIF(TRIM(service_name), ''''), LOWER(TRIM(service_type))),
         ''price'', CAST(IFNULL(base_price, 0) AS DECIMAL(10,2)),
         ''status'', IF(IFNULL(status, 1) = 0, 0, 1)
       )
     ),
     JSON_OBJECT()
   )
   FROM youyou_price_config',
  'SELECT @YYLW_CFG_JSON := JSON_OBJECT()'
);
PREPARE stmt_seed_yylw FROM @sql_seed_yylw;
EXECUTE stmt_seed_yylw;
DEALLOCATE PREPARE stmt_seed_yylw;

-- =========================================================
-- 2) Build zwlw config from qingka_wangke_lunwen (__HYPZ_ZWLW_CFG__)
-- =========================================================
SET @has_lunwen_table := (
  SELECT COUNT(*)
  FROM information_schema.TABLES
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'qingka_wangke_lunwen'
);

SET @ZWLW_CFG_JSON := JSON_OBJECT();
SET @sql_seed_zwlw := IF(
  @has_lunwen_table > 0,
  'SELECT @ZWLW_CFG_JSON := IFNULL(
     JSON_OBJECTAGG(
       LOWER(TRIM(t.shopcode)),
       JSON_OBJECT(
         ''serviceName'', IFNULL(NULLIF(TRIM(t.title), ''''), LOWER(TRIM(t.shopcode))),
         ''price'', CAST(IFNULL(t.price, 0) AS DECIMAL(10,2)),
         ''status'', IF(SUBSTRING_INDEX(IFNULL(t.order_id, ''''), '':'' , -1) = ''0'', 0, 1)
       )
     ),
     JSON_OBJECT()
   )
   FROM qingka_wangke_lunwen t
   INNER JOIN (
     SELECT LOWER(TRIM(shopcode)) AS k, MAX(id) AS max_id
     FROM qingka_wangke_lunwen
     WHERE order_id LIKE ''__HYPZ_ZWLW_CFG__:%''
       AND shopcode IS NOT NULL
       AND TRIM(shopcode) <> ''''
     GROUP BY LOWER(TRIM(shopcode))
   ) x ON x.max_id = t.id',
  'SELECT @ZWLW_CFG_JSON := JSON_OBJECT()'
);
PREPARE stmt_seed_zwlw FROM @sql_seed_zwlw;
EXECUTE stmt_seed_zwlw;
DEALLOCATE PREPARE stmt_seed_zwlw;

-- =========================================================
-- 3) Build adzs config
--    priority: aidian_price_config
--    fallback: qingka_wangke_lunwen (__HYPZ_ADZS_CFG__)
-- =========================================================
SET @has_aidian_price_table := (
  SELECT COUNT(*)
  FROM information_schema.TABLES
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'aidian_price_config'
);

SET @ADZS_CFG_JSON := JSON_OBJECT();
SET @sql_seed_adzs_from_aidian := IF(
  @has_aidian_price_table > 0,
  'SELECT @ADZS_CFG_JSON := IFNULL(
     JSON_OBJECTAGG(
       LOWER(TRIM(service_type)),
       JSON_OBJECT(
         ''serviceName'', IFNULL(NULLIF(TRIM(service_name), ''''), LOWER(TRIM(service_type))),
         ''price'', CAST(IFNULL(base_price, 0) AS DECIMAL(10,2)),
         ''status'', IF(IFNULL(status, 1) = 0, 0, 1)
       )
     ),
     JSON_OBJECT()
   )
   FROM aidian_price_config',
  'SELECT @ADZS_CFG_JSON := JSON_OBJECT()'
);
PREPARE stmt_seed_adzs_from_aidian FROM @sql_seed_adzs_from_aidian;
EXECUTE stmt_seed_adzs_from_aidian;
DEALLOCATE PREPARE stmt_seed_adzs_from_aidian;

SET @sql_seed_adzs_from_lunwen := IF(
  @has_lunwen_table > 0,
  'SELECT @ADZS_CFG_JSON := IF(
     JSON_LENGTH(@ADZS_CFG_JSON) > 0,
     @ADZS_CFG_JSON,
     IFNULL(
       (
         SELECT JSON_OBJECTAGG(
           LOWER(TRIM(t.shopcode)),
           JSON_OBJECT(
             ''serviceName'', IFNULL(NULLIF(TRIM(t.title), ''''), LOWER(TRIM(t.shopcode))),
             ''price'', CAST(IFNULL(t.price, 0) AS DECIMAL(10,2)),
             ''status'', IF(SUBSTRING_INDEX(IFNULL(t.order_id, ''''), '':'' , -1) = ''0'', 0, 1)
           )
         )
         FROM qingka_wangke_lunwen t
         INNER JOIN (
           SELECT LOWER(TRIM(shopcode)) AS k, MAX(id) AS max_id
           FROM qingka_wangke_lunwen
           WHERE order_id LIKE ''__HYPZ_ADZS_CFG__:%''
             AND shopcode IS NOT NULL
             AND TRIM(shopcode) <> ''''
           GROUP BY LOWER(TRIM(shopcode))
         ) x ON x.max_id = t.id
       ),
       JSON_OBJECT()
     )
   )',
  'SELECT @ADZS_CFG_JSON := @ADZS_CFG_JSON'
);
PREPARE stmt_seed_adzs_from_lunwen FROM @sql_seed_adzs_from_lunwen;
EXECUTE stmt_seed_adzs_from_lunwen;
DEALLOCATE PREPARE stmt_seed_adzs_from_lunwen;

-- =========================================================
-- 3.1) Fallback defaults when source tables are missing/empty
-- =========================================================
SET @YYLW_CFG_JSON = IF(
  JSON_LENGTH(@YYLW_CFG_JSON) > 0,
  @YYLW_CFG_JSON,
  JSON_OBJECT(
    'paper', JSON_OBJECT('serviceName', '论文生成', 'price', 5.00, 'status', 1),
    'rewrite_text', JSON_OBJECT('serviceName', '文本改写', 'price', 16.25, 'status', 1),
    'rewrite_document', JSON_OBJECT('serviceName', '文档改写', 'price', 16.25, 'status', 1),
    'polish_text', JSON_OBJECT('serviceName', '文本润色', 'price', 16.25, 'status', 1),
    'polish_document', JSON_OBJECT('serviceName', '文档润色', 'price', 16.25, 'status', 1),
    'taskbook', JSON_OBJECT('serviceName', '任务书', 'price', 16.25, 'status', 1),
    'proposal', JSON_OBJECT('serviceName', '开题报告', 'price', 13.25, 'status', 1),
    'reduce_aigc', JSON_OBJECT('serviceName', 'AIGC降痕', 'price', 25.00, 'status', 1)
  )
);

SET @ZWLW_CFG_JSON = IF(
  JSON_LENGTH(@ZWLW_CFG_JSON) > 0,
  @ZWLW_CFG_JSON,
  JSON_OBJECT(
    'zhiwen6000', JSON_OBJECT('serviceName', '论文6000字', 'price', 20.00, 'status', 1),
    'zhiwen8000', JSON_OBJECT('serviceName', '论文8000字', 'price', 26.00, 'status', 1),
    'zhiwen10000', JSON_OBJECT('serviceName', '论文10000字', 'price', 32.00, 'status', 1),
    'zhiwen12000', JSON_OBJECT('serviceName', '论文12000字', 'price', 38.00, 'status', 1),
    'zhiwen15000', JSON_OBJECT('serviceName', '论文15000字', 'price', 46.00, 'status', 1),
    'zhiwenktbg', JSON_OBJECT('serviceName', '论文增值服务-开题报告', 'price', 2.00, 'status', 1),
    'zhiwenrws', JSON_OBJECT('serviceName', '论文增值服务-任务书', 'price', 2.00, 'status', 1),
    'zhiwenjiangchong', JSON_OBJECT('serviceName', '论文增值服务-降低AIGC痕迹', 'price', 5.00, 'status', 1),
    'zhiwenjdaigcl', JSON_OBJECT('serviceName', '论文服务-查重/AIGC降重(千字)', 'price', 5.00, 'status', 1),
    'zhiwenxgdl', JSON_OBJECT('serviceName', '论文服务-段落改写(千字)', 'price', 5.00, 'status', 1)
  )
);

SET @ADZS_CFG_JSON = IF(
  JSON_LENGTH(@ADZS_CFG_JSON) > 0,
  @ADZS_CFG_JSON,
  JSON_OBJECT(
    'adlw', JSON_OBJECT('serviceName', '高级论文', 'price', 20.00, 'status', 1),
    'adlwkt', JSON_OBJECT('serviceName', '论文增值服务-开题报告', 'price', 0.50, 'status', 1),
    'adlwrws', JSON_OBJECT('serviceName', '论文增值服务-任务书', 'price', 0.50, 'status', 1),
    'adlwaigc', JSON_OBJECT('serviceName', '论文增值服务-AIGC降重', 'price', 0.50, 'status', 1),
    'adkaiti', JSON_OBJECT('serviceName', '开题报告', 'price', 5.00, 'status', 1),
    'adrws', JSON_OBJECT('serviceName', '任务书', 'price', 5.00, 'status', 1),
    'adreduceaigc', JSON_OBJECT('serviceName', 'AIGC降重', 'price', 0.80, 'status', 1)
  )
);

-- =========================================================
-- 4) Normalize goods_pz to object for target paper rows
-- =========================================================
UPDATE qingka_wangke_huoyuan
SET goods_pz = JSON_OBJECT()
WHERE LOWER(TRIM(IFNULL(pt, ''))) IN ('yylw', 'youyou', 'zwlw', 'zhiwen', 'adzs', 'adlw', 'aidian')
  AND (
    LOWER(TRIM(IFNULL(biz_category, 'lunwen'))) = 'lunwen'
    OR TRIM(IFNULL(biz_category, '')) = ''
  )
  AND (
    goods_pz IS NULL
    OR JSON_TYPE(goods_pz) <> 'OBJECT'
  );

-- =========================================================
-- 5) Write merged config into goods_pz
-- =========================================================
UPDATE qingka_wangke_huoyuan
SET goods_pz = JSON_SET(
  goods_pz,
  '$.yylw_service_config',
  JSON_EXTRACT(@YYLW_CFG_JSON, '$')
)
WHERE LOWER(TRIM(IFNULL(pt, ''))) IN ('yylw', 'youyou')
  AND (
    LOWER(TRIM(IFNULL(biz_category, 'lunwen'))) = 'lunwen'
    OR TRIM(IFNULL(biz_category, '')) = ''
  );

UPDATE qingka_wangke_huoyuan
SET goods_pz = JSON_SET(
  goods_pz,
  '$.zwlw_service_config',
  JSON_EXTRACT(@ZWLW_CFG_JSON, '$')
)
WHERE LOWER(TRIM(IFNULL(pt, ''))) IN ('zwlw', 'zhiwen')
  AND (
    LOWER(TRIM(IFNULL(biz_category, 'lunwen'))) = 'lunwen'
    OR TRIM(IFNULL(biz_category, '')) = ''
  );

UPDATE qingka_wangke_huoyuan
SET goods_pz = JSON_SET(
  goods_pz,
  '$.adzs_service_config',
  JSON_EXTRACT(@ADZS_CFG_JSON, '$')
)
WHERE LOWER(TRIM(IFNULL(pt, ''))) IN ('adzs', 'adlw', 'aidian')
  AND (
    LOWER(TRIM(IFNULL(biz_category, 'lunwen'))) = 'lunwen'
    OR TRIM(IFNULL(biz_category, '')) = ''
  );

-- cleanup alias keys
UPDATE qingka_wangke_huoyuan
SET goods_pz = JSON_REMOVE(
  goods_pz,
  '$.yylwPriceConfig',
  '$.yylw_price_config',
  '$.zwlwPriceConfig',
  '$.zwlw_price_config',
  '$.adzsPriceConfig',
  '$.adzs_price_config'
)
WHERE LOWER(TRIM(IFNULL(pt, ''))) IN ('yylw', 'youyou', 'zwlw', 'zhiwen', 'adzs', 'adlw', 'aidian')
   OR LOWER(TRIM(IFNULL(biz_category, 'lunwen'))) = 'lunwen';

-- =========================================================
-- 6) Cleanup old tables (backup first if needed)
-- =========================================================
DROP TABLE IF EXISTS youyou_price_config;
DROP TABLE IF EXISTS aidian_price_config;
DROP TABLE IF EXISTS qingka_wangke_lunwen;

-- =========================================================
-- 7) Verify
-- =========================================================
SELECT hid, pt, biz_category, JSON_EXTRACT(goods_pz, '$.yylw_service_config') AS yylw_service_config
FROM qingka_wangke_huoyuan
WHERE LOWER(TRIM(IFNULL(pt, ''))) IN ('yylw', 'youyou')
ORDER BY hid DESC;

SELECT hid, pt, biz_category, JSON_EXTRACT(goods_pz, '$.zwlw_service_config') AS zwlw_service_config
FROM qingka_wangke_huoyuan
WHERE LOWER(TRIM(IFNULL(pt, ''))) IN ('zwlw', 'zhiwen')
ORDER BY hid DESC;

SELECT hid, pt, biz_category, JSON_EXTRACT(goods_pz, '$.adzs_service_config') AS adzs_service_config
FROM qingka_wangke_huoyuan
WHERE LOWER(TRIM(IFNULL(pt, ''))) IN ('adzs', 'adlw', 'aidian')
ORDER BY hid DESC;

SET FOREIGN_KEY_CHECKS = 1;
