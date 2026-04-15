-- 06_paper_goods_pz_backfill_defaults.sql
-- Purpose:
-- 1) Backfill missing yylw/zwlw service config into qingka_wangke_huoyuan.goods_pz
-- 2) Keep existing non-empty config unchanged
-- 3) Works on MySQL 5.7 JSON functions without CAST(... AS JSON)

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- yylw defaults
SET @YYLW_DEFAULT_CFG = JSON_OBJECT(
  'paper', JSON_OBJECT('serviceName', '论文生成', 'price', 5.00, 'status', 1),
  'rewrite_text', JSON_OBJECT('serviceName', '文本改写', 'price', 16.25, 'status', 1),
  'rewrite_document', JSON_OBJECT('serviceName', '文档改写', 'price', 16.25, 'status', 1),
  'polish_text', JSON_OBJECT('serviceName', '文本润色', 'price', 16.25, 'status', 1),
  'polish_document', JSON_OBJECT('serviceName', '文档润色', 'price', 16.25, 'status', 1),
  'taskbook', JSON_OBJECT('serviceName', '任务书', 'price', 16.25, 'status', 1),
  'proposal', JSON_OBJECT('serviceName', '开题报告', 'price', 13.25, 'status', 1),
  'reduce_aigc', JSON_OBJECT('serviceName', 'AIGC降痕', 'price', 25.00, 'status', 1)
);

-- zwlw defaults
SET @ZWLW_DEFAULT_CFG = JSON_OBJECT(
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
);

-- Normalize goods_pz to object first for yylw/zwlw rows
UPDATE qingka_wangke_huoyuan
SET goods_pz = JSON_OBJECT()
WHERE LOWER(TRIM(IFNULL(pt, ''))) IN ('yylw', 'youyou', 'zwlw', 'zhiwen')
  AND (
    goods_pz IS NULL
    OR JSON_TYPE(goods_pz) <> 'OBJECT'
  );

-- Backfill yylw config only when missing/empty
UPDATE qingka_wangke_huoyuan
SET goods_pz = JSON_SET(
  goods_pz,
  '$.yylw_service_config',
  JSON_EXTRACT(@YYLW_DEFAULT_CFG, '$')
)
WHERE LOWER(TRIM(IFNULL(pt, ''))) IN ('yylw', 'youyou')
  AND (
    LOWER(TRIM(IFNULL(biz_category, 'lunwen'))) = 'lunwen'
    OR TRIM(IFNULL(biz_category, '')) = ''
  )
  AND (
    JSON_EXTRACT(goods_pz, '$.yylw_service_config') IS NULL
    OR JSON_TYPE(JSON_EXTRACT(goods_pz, '$.yylw_service_config')) <> 'OBJECT'
    OR JSON_LENGTH(JSON_EXTRACT(goods_pz, '$.yylw_service_config')) = 0
  );

-- Backfill zwlw config only when missing/empty
UPDATE qingka_wangke_huoyuan
SET goods_pz = JSON_SET(
  goods_pz,
  '$.zwlw_service_config',
  JSON_EXTRACT(@ZWLW_DEFAULT_CFG, '$')
)
WHERE LOWER(TRIM(IFNULL(pt, ''))) IN ('zwlw', 'zhiwen')
  AND (
    LOWER(TRIM(IFNULL(biz_category, 'lunwen'))) = 'lunwen'
    OR TRIM(IFNULL(biz_category, '')) = ''
  )
  AND (
    JSON_EXTRACT(goods_pz, '$.zwlw_service_config') IS NULL
    OR JSON_TYPE(JSON_EXTRACT(goods_pz, '$.zwlw_service_config')) <> 'OBJECT'
    OR JSON_LENGTH(JSON_EXTRACT(goods_pz, '$.zwlw_service_config')) = 0
  );

SELECT hid, pt, biz_category, JSON_EXTRACT(goods_pz, '$.yylw_service_config') AS yylw_service_config
FROM qingka_wangke_huoyuan
WHERE LOWER(TRIM(IFNULL(pt, ''))) IN ('yylw', 'youyou')
ORDER BY hid DESC;

SELECT hid, pt, biz_category, JSON_EXTRACT(goods_pz, '$.zwlw_service_config') AS zwlw_service_config
FROM qingka_wangke_huoyuan
WHERE LOWER(TRIM(IFNULL(pt, ''))) IN ('zwlw', 'zhiwen')
ORDER BY hid DESC;

SET FOREIGN_KEY_CHECKS = 1;
