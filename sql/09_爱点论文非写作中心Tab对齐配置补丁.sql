-- 09_爱点论文非写作中心Tab对齐配置补丁.sql
-- Date: 2026-04-06
-- Scope:
--   1) 兜底补齐 goods_pz.adzs_service_config 的非写作中心核心服务项
--   2) 兜底补齐 autodoc_config
--   3) 不改表结构，仅更新 JSON 配置

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

START TRANSACTION;

UPDATE qingka_wangke_huoyuan
SET goods_pz = JSON_SET(
  IF(goods_pz IS NULL OR JSON_TYPE(goods_pz) <> 'OBJECT', JSON_OBJECT(), goods_pz),
  '$.adzs_service_config.adppt',
  COALESCE(
    JSON_EXTRACT(IF(goods_pz IS NULL OR JSON_TYPE(goods_pz) <> 'OBJECT', JSON_OBJECT(), goods_pz), '$.adzs_service_config.adppt'),
    JSON_OBJECT('serviceName', 'PPT生成', 'price', 5.00, 'status', 1)
  ),
  '$.adzs_service_config.adreduceaigc',
  COALESCE(
    JSON_EXTRACT(IF(goods_pz IS NULL OR JSON_TYPE(goods_pz) <> 'OBJECT', JSON_OBJECT(), goods_pz), '$.adzs_service_config.adreduceaigc'),
    JSON_OBJECT('serviceName', 'AIGC降重', 'price', 0.80, 'status', 1)
  ),
  '$.adzs_service_config.adkaiti',
  COALESCE(
    JSON_EXTRACT(IF(goods_pz IS NULL OR JSON_TYPE(goods_pz) <> 'OBJECT', JSON_OBJECT(), goods_pz), '$.adzs_service_config.adkaiti'),
    JSON_OBJECT('serviceName', '开题报告', 'price', 2.00, 'status', 1)
  ),
  '$.adzs_service_config.adrws',
  COALESCE(
    JSON_EXTRACT(IF(goods_pz IS NULL OR JSON_TYPE(goods_pz) <> 'OBJECT', JSON_OBJECT(), goods_pz), '$.adzs_service_config.adrws'),
    JSON_OBJECT('serviceName', '任务书', 'price', 2.00, 'status', 1)
  ),
  '$.adzs_service_config.adshixi',
  COALESCE(
    JSON_EXTRACT(IF(goods_pz IS NULL OR JSON_TYPE(goods_pz) <> 'OBJECT', JSON_OBJECT(), goods_pz), '$.adzs_service_config.adshixi'),
    JSON_OBJECT('serviceName', '实习报告', 'price', 2.00, 'status', 1)
  ),
  '$.adzs_service_config.adshizirizhi',
  COALESCE(
    JSON_EXTRACT(IF(goods_pz IS NULL OR JSON_TYPE(goods_pz) <> 'OBJECT', JSON_OBJECT(), goods_pz), '$.adzs_service_config.adshizirizhi'),
    JSON_OBJECT('serviceName', '实习日志', 'price', 2.00, 'status', 1)
  ),
  '$.adzs_service_config.adwenxain',
  COALESCE(
    JSON_EXTRACT(IF(goods_pz IS NULL OR JSON_TYPE(goods_pz) <> 'OBJECT', JSON_OBJECT(), goods_pz), '$.adzs_service_config.adwenxain'),
    JSON_OBJECT('serviceName', '文献获取', 'price', 0.00, 'status', 1)
  ),
  '$.adzs_service_config.adrewrite',
  COALESCE(
    JSON_EXTRACT(IF(goods_pz IS NULL OR JSON_TYPE(goods_pz) <> 'OBJECT', JSON_OBJECT(), goods_pz), '$.adzs_service_config.adrewrite'),
    JSON_OBJECT('serviceName', '段落改写', 'price', 0.00, 'status', 1)
  ),
  '$.adzs_service_config.adillustration',
  COALESCE(
    JSON_EXTRACT(IF(goods_pz IS NULL OR JSON_TYPE(goods_pz) <> 'OBJECT', JSON_OBJECT(), goods_pz), '$.adzs_service_config.adillustration'),
    JSON_OBJECT('serviceName', '段落配图', 'price', 0.00, 'status', 1)
  ),
  '$.adzs_service_config.adcreatechart',
  COALESCE(
    JSON_EXTRACT(IF(goods_pz IS NULL OR JSON_TYPE(goods_pz) <> 'OBJECT', JSON_OBJECT(), goods_pz), '$.adzs_service_config.adcreatechart'),
    JSON_OBJECT('serviceName', '图表生成', 'price', 0.00, 'status', 1)
  ),
  '$.adzs_service_config.adcreatetitle',
  COALESCE(
    JSON_EXTRACT(IF(goods_pz IS NULL OR JSON_TYPE(goods_pz) <> 'OBJECT', JSON_OBJECT(), goods_pz), '$.adzs_service_config.adcreatetitle'),
    JSON_OBJECT('serviceName', '题目生成', 'price', 0.00, 'status', 1)
  ),
  '$.adzs_service_config.adcreateoutline',
  COALESCE(
    JSON_EXTRACT(IF(goods_pz IS NULL OR JSON_TYPE(goods_pz) <> 'OBJECT', JSON_OBJECT(), goods_pz), '$.adzs_service_config.adcreateoutline'),
    JSON_OBJECT('serviceName', '大纲生成', 'price', 0.00, 'status', 1)
  ),
  '$.autodoc_config',
  COALESCE(
    JSON_EXTRACT(IF(goods_pz IS NULL OR JSON_TYPE(goods_pz) <> 'OBJECT', JSON_OBJECT(), goods_pz), '$.autodoc_config'),
    JSON_OBJECT('enabled', 1, 'createEnabled', 1, 'listPageSize', 20)
  )
)
WHERE biz_category = 'lunwen'
  AND LOWER(TRIM(IFNULL(pt, ''))) IN ('adzs', 'adlw', 'aidian');

COMMIT;

-- 验证
SELECT
  hid,
  pt,
  JSON_EXTRACT(goods_pz, '$.adzs_service_config.adppt') AS adppt_cfg,
  JSON_EXTRACT(goods_pz, '$.adzs_service_config.adreduceaigc') AS adreduceaigc_cfg,
  JSON_EXTRACT(goods_pz, '$.adzs_service_config.adkaiti') AS adkaiti_cfg,
  JSON_EXTRACT(goods_pz, '$.adzs_service_config.adrws') AS adrws_cfg,
  JSON_EXTRACT(goods_pz, '$.adzs_service_config.adshixi') AS adshixi_cfg,
  JSON_EXTRACT(goods_pz, '$.adzs_service_config.adshizirizhi') AS adshizirizhi_cfg,
  JSON_EXTRACT(goods_pz, '$.adzs_service_config.adwenxain') AS adwenxain_cfg,
  JSON_EXTRACT(goods_pz, '$.adzs_service_config.adrewrite') AS adrewrite_cfg,
  JSON_EXTRACT(goods_pz, '$.adzs_service_config.adillustration') AS adillustration_cfg,
  JSON_EXTRACT(goods_pz, '$.adzs_service_config.adcreatechart') AS adcreatechart_cfg,
  JSON_EXTRACT(goods_pz, '$.adzs_service_config.adcreatetitle') AS adcreatetitle_cfg,
  JSON_EXTRACT(goods_pz, '$.adzs_service_config.adcreateoutline') AS adcreateoutline_cfg,
  JSON_EXTRACT(goods_pz, '$.autodoc_config') AS autodoc_cfg
FROM qingka_wangke_huoyuan
WHERE biz_category = 'lunwen'
  AND LOWER(TRIM(IFNULL(pt, ''))) IN ('adzs', 'adlw', 'aidian')
ORDER BY hid DESC;

SET FOREIGN_KEY_CHECKS = 1;
