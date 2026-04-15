-- 08_爱点论文写作中心兼容性热修复.sql
-- Date: 2026-04-06
-- Scope:
--   1) 写作中心推荐题目/大纲工具服务键兜底（goods_pz.adzs_service_config）
--   2) 仅做 JSON 配置补齐，不改表结构
--   3) 价格读取/扣费仍统一走 qingka_wangke_huoyuan.goods_pz

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

START TRANSACTION;

UPDATE qingka_wangke_huoyuan
SET goods_pz = JSON_SET(
    IF(goods_pz IS NULL OR JSON_TYPE(goods_pz) <> 'OBJECT', JSON_OBJECT(), goods_pz),
    '$.adzs_service_config.adcreatetitle',
    IFNULL(
      JSON_EXTRACT(
        IF(goods_pz IS NULL OR JSON_TYPE(goods_pz) <> 'OBJECT', JSON_OBJECT(), goods_pz),
        '$.adzs_service_config.adcreatetitle'
      ),
      JSON_OBJECT('price', 0, 'status', 1, 'serviceName', '题目生成')
    ),
    '$.adzs_service_config.adcreateoutline',
    IFNULL(
      JSON_EXTRACT(
        IF(goods_pz IS NULL OR JSON_TYPE(goods_pz) <> 'OBJECT', JSON_OBJECT(), goods_pz),
        '$.adzs_service_config.adcreateoutline'
      ),
      JSON_OBJECT('price', 0, 'status', 1, 'serviceName', '大纲生成')
    )
)
WHERE biz_category = 'lunwen'
  AND pt IN ('adzs', 'adlw', 'aidian');

COMMIT;

-- 验证：检查论文货源的核心服务键
SELECT
  hid,
  pt,
  JSON_EXTRACT(goods_pz, '$.adzs_service_config.adcreatetitle') AS adcreatetitle_cfg,
  JSON_EXTRACT(goods_pz, '$.adzs_service_config.adcreateoutline') AS adcreateoutline_cfg
FROM qingka_wangke_huoyuan
WHERE biz_category = 'lunwen'
  AND pt IN ('adzs', 'adlw', 'aidian');

SET FOREIGN_KEY_CHECKS = 1;

