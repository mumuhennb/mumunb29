/*
  LWXD/YYLW - paper tab parity patch
  Date: 2026-04-04
  Goal:
  1) keep upstream source aligned with hypz paper category (pt=yylw/youyou + biz_category=lunwen)
  2) ensure paper-tab required service pricing rows exist (paper/taskbook/proposal/reduce_aigc)
*/

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

START TRANSACTION;

-- 1) 强制 yylw/youyou 货源归类到论文大类（供 /lwxd/yylw 与 hypz 页面统一读取）
UPDATE qingka_wangke_huoyuan
SET biz_category = 'lunwen'
WHERE LOWER(TRIM(COALESCE(pt, ''))) IN ('yylw', 'youyou')
  AND LOWER(TRIM(COALESCE(biz_category, ''))) <> 'lunwen';

-- 2) 保底服务价格配置（存在则仅校正 service_name，不覆盖现有价格）
INSERT INTO youyou_price_config (service_type, service_name, base_price, status, remark)
VALUES
  ('paper', '论文生成', 1.20, 1, 'per 1000 words'),
  ('taskbook', '任务书', 5.00, 1, 'per task'),
  ('proposal', '开题报告', 5.00, 1, 'per task'),
  ('reduce_aigc', 'AIGC降痕', 8.00, 1, 'per task')
ON DUPLICATE KEY UPDATE
  service_name = VALUES(service_name),
  remark = VALUES(remark);

COMMIT;

-- verify: hypz source rows
SELECT
  LOWER(TRIM(COALESCE(pt, ''))) AS pt,
  LOWER(TRIM(COALESCE(biz_category, ''))) AS biz_category,
  TRIM(COALESCE(status, '')) AS status,
  COUNT(*) AS cnt
FROM qingka_wangke_huoyuan
WHERE LOWER(TRIM(COALESCE(pt, ''))) IN ('yylw', 'youyou')
GROUP BY LOWER(TRIM(COALESCE(pt, ''))), LOWER(TRIM(COALESCE(biz_category, ''))), TRIM(COALESCE(status, ''))
ORDER BY cnt DESC;

-- verify: required service rows
SELECT service_type, service_name, base_price, status, remark
FROM youyou_price_config
WHERE service_type IN ('paper', 'taskbook', 'proposal', 'reduce_aigc')
ORDER BY service_type;

SET FOREIGN_KEY_CHECKS = 1;
