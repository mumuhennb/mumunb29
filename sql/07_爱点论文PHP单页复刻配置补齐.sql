-- 07_爱点论文PHP单页复刻配置补齐.sql
-- 目的：
-- 1) 补齐 adzs/adlw/aidian 论文货源的 goods_pz 结构
-- 2) 确保 goods_pz.adzs_service_config 包含 adppt 与核心服务键
-- 3) 预置 goods_pz.autodoc_config，供“制作新模板/模板列表”页面使用

-- Step 1: 目标货源 goods_pz 归一化为 JSON OBJECT
UPDATE qingka_wangke_huoyuan
SET goods_pz = CASE
  WHEN goods_pz IS NULL OR JSON_TYPE(goods_pz) <> 'OBJECT' THEN JSON_OBJECT()
  ELSE goods_pz
END
WHERE LOWER(TRIM(IFNULL(pt, ''))) IN ('adzs', 'adlw', 'aidian')
  AND (
    LOWER(TRIM(IFNULL(biz_category, ''))) = 'lunwen'
    OR TRIM(IFNULL(biz_category, '')) = ''
    OR biz_category IS NULL
  );

-- Step 2: 核心价格配置缺失时回填默认 adzs_service_config
SET @adzs_service_defaults := CAST(
  '{
    "adlw":{"serviceName":"高级论文","price":20,"status":1},
    "adlwkt":{"serviceName":"论文增值服务-开题报告","price":0.1,"status":1},
    "adlwrws":{"serviceName":"论文增值服务-任务书","price":0.1,"status":1},
    "adlwaigc":{"serviceName":"论文增值服务-AIGC降重","price":0.5,"status":1},
    "adkaiti":{"serviceName":"开题报告","price":2,"status":1},
    "adrws":{"serviceName":"任务书","price":2,"status":1},
    "adshixi":{"serviceName":"实习报告","price":2,"status":1},
    "adshizirizhi":{"serviceName":"实习日志","price":2,"status":1},
    "adreduceaigc":{"serviceName":"AIGC降重","price":0.8,"status":1},
    "adppt":{"serviceName":"PPT生成","price":5,"status":1}
  }' AS JSON
);

UPDATE qingka_wangke_huoyuan
SET goods_pz = JSON_SET(
  goods_pz,
  '$.adzs_service_config',
  CASE
    WHEN JSON_EXTRACT(goods_pz, '$.adzs_service_config') IS NULL
      OR JSON_TYPE(JSON_EXTRACT(goods_pz, '$.adzs_service_config')) <> 'OBJECT'
      OR JSON_LENGTH(JSON_EXTRACT(goods_pz, '$.adzs_service_config')) = 0
    THEN @adzs_service_defaults
    ELSE JSON_EXTRACT(goods_pz, '$.adzs_service_config')
  END
)
WHERE LOWER(TRIM(IFNULL(pt, ''))) IN ('adzs', 'adlw', 'aidian')
  AND (
    LOWER(TRIM(IFNULL(biz_category, ''))) = 'lunwen'
    OR TRIM(IFNULL(biz_category, '')) = ''
    OR biz_category IS NULL
  );

-- Step 3: adppt 服务键单独兜底（兼容历史配置不完整）
UPDATE qingka_wangke_huoyuan
SET goods_pz = JSON_SET(
  goods_pz,
  '$.adzs_service_config.adppt',
  COALESCE(
    JSON_EXTRACT(goods_pz, '$.adzs_service_config.adppt'),
    JSON_OBJECT('serviceName', 'PPT生成', 'price', 5.00, 'status', 1)
  )
)
WHERE LOWER(TRIM(IFNULL(pt, ''))) IN ('adzs', 'adlw', 'aidian')
  AND (
    LOWER(TRIM(IFNULL(biz_category, ''))) = 'lunwen'
    OR TRIM(IFNULL(biz_category, '')) = ''
    OR biz_category IS NULL
  );

-- Step 4: 预置 autodoc 页面配置（页面开关与默认分页）
UPDATE qingka_wangke_huoyuan
SET goods_pz = JSON_SET(
  goods_pz,
  '$.autodoc_config',
  COALESCE(
    JSON_EXTRACT(goods_pz, '$.autodoc_config'),
    JSON_OBJECT(
      'enabled', 1,
      'createEnabled', 1,
      'listPageSize', 20
    )
  )
)
WHERE LOWER(TRIM(IFNULL(pt, ''))) IN ('adzs', 'adlw', 'aidian')
  AND (
    LOWER(TRIM(IFNULL(biz_category, ''))) = 'lunwen'
    OR TRIM(IFNULL(biz_category, '')) = ''
    OR biz_category IS NULL
  );

-- Step 5: 验证输出
SELECT
  hid,
  pt,
  biz_category,
  JSON_EXTRACT(goods_pz, '$.adzs_service_config.adppt') AS adppt_cfg,
  JSON_EXTRACT(goods_pz, '$.autodoc_config') AS autodoc_cfg
FROM qingka_wangke_huoyuan
WHERE LOWER(TRIM(IFNULL(pt, ''))) IN ('adzs', 'adlw', 'aidian')
ORDER BY hid DESC;
