-- =========================================================
-- 03_爱点助手订单表与价格初始化.sql
-- 目标：
-- 1) 不新增 aidian_* 表，价格配置统一写入 qingka_wangke_huoyuan.goods_pz
-- 2) 不依赖旧表/旧字段兼容，仅按当前结构初始化
-- =========================================================

DROP TEMPORARY TABLE IF EXISTS tmp_adzs_service_cfg;
CREATE TEMPORARY TABLE tmp_adzs_service_cfg (
  service_key varchar(64) NOT NULL,
  service_name varchar(255) NOT NULL,
  price decimal(10,2) NOT NULL DEFAULT 0.00,
  status tinyint(1) NOT NULL DEFAULT 1,
  PRIMARY KEY (service_key)
) ENGINE=Memory DEFAULT CHARSET=utf8mb4;

-- 默认配置（与后端 preset 对齐）
INSERT INTO tmp_adzs_service_cfg(service_key, service_name, price, status) VALUES
('adlw', '高级论文', 20.00, 1),
('adlwkt', '论文增值服务-开题报告', 0.50, 1),
('adlwrws', '论文增值服务-任务书', 0.50, 1),
('adlwaigc', '论文增值服务-AIGC降重', 0.50, 1),
('adkaiti', '开题报告', 5.00, 1),
('adrws', '任务书', 5.00, 1),
('adshixi', '实习报告', 2.00, 1),
('adshizirizhi', '实习日志', 2.00, 1),
('adreduceaigc', 'AIGC降重', 0.80, 1),
('adwenxain', '文献获取', 0.00, 1),
('adrewrite', '段落改写', 0.00, 1),
('adillustration', '段落配图', 0.00, 1),
('adcreatechart', '图表生成', 0.00, 1),
('adcreatetitle', '题目生成', 0.00, 1),
('adcreateoutline', '大纲生成', 0.00, 1),
('adaigc', 'AIGC金额估算', 0.00, 1),
('adppt', 'PPT生成', 5.00, 1)
ON DUPLICATE KEY UPDATE
  service_name = VALUES(service_name),
  price = VALUES(price),
  status = VALUES(status);

-- 确保 goods_pz 列存在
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

-- 选择目标货源（优先 adzs + 启用 + lunwen）
SET @target_hid := (
  SELECT hid
  FROM qingka_wangke_huoyuan
  WHERE LOWER(TRIM(IFNULL(pt, ''))) IN ('adzs', 'adlw', 'aidian')
  ORDER BY
    CASE WHEN IFNULL(status, '0') = '0' THEN 0 ELSE 1 END,
    CASE WHEN LOWER(TRIM(IFNULL(biz_category, ''))) = 'lunwen' THEN 0 ELSE 1 END,
    CASE
      WHEN LOWER(TRIM(IFNULL(pt, ''))) = 'adzs' THEN 0
      WHEN LOWER(TRIM(IFNULL(pt, ''))) = 'adlw' THEN 1
      ELSE 2
    END,
    hid DESC
  LIMIT 1
);

SET @adzs_cfg_json := (
  SELECT JSON_OBJECTAGG(
    service_key,
    JSON_OBJECT(
      'serviceName', service_name,
      'price', CAST(price AS DECIMAL(10,2)),
      'status', CASE WHEN status = 0 THEN 0 ELSE 1 END
    )
  )
  FROM tmp_adzs_service_cfg
);

-- 初始化爱点助手价格配置（若已有配置则不覆盖）
UPDATE qingka_wangke_huoyuan
SET goods_pz = JSON_SET(
  IF(
    JSON_VALID(CAST(IFNULL(goods_pz, '{}') AS CHAR)),
    CAST(IFNULL(goods_pz, '{}') AS JSON),
    JSON_OBJECT()
  ),
  '$.adzs_service_config',
  CAST(@adzs_cfg_json AS JSON)
)
WHERE hid = @target_hid
  AND @target_hid IS NOT NULL
  AND JSON_EXTRACT(
    IF(
      JSON_VALID(CAST(IFNULL(goods_pz, '{}') AS CHAR)),
      CAST(IFNULL(goods_pz, '{}') AS JSON),
      JSON_OBJECT()
    ),
    '$.adzs_service_config'
  ) IS NULL;

-- 目标货源若未归类则归类为论文
UPDATE qingka_wangke_huoyuan
SET biz_category = 'lunwen'
WHERE hid = @target_hid
  AND @target_hid IS NOT NULL
  AND (biz_category IS NULL OR TRIM(biz_category) = '');

SELECT @target_hid AS target_hid;
SELECT service_key, service_name, price, status FROM tmp_adzs_service_cfg ORDER BY service_key;
SELECT hid, pt, biz_category, JSON_EXTRACT(goods_pz, '$.adzs_service_config') AS adzs_service_config
FROM qingka_wangke_huoyuan
WHERE hid = @target_hid;

DROP TEMPORARY TABLE IF EXISTS tmp_adzs_service_cfg;
