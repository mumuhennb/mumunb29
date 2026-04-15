/*
  货源配置大类修复脚本（网课/论文/打卡）
  说明：
  1) 将优优论文（pt=yylw）统一归类到论文大类 lunwen
  2) 补齐常见打卡类型的大类为 daka
  3) 其余空大类默认归类到 wangke
*/

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

START TRANSACTION;

-- 1) 优优论文归类到论文大类
UPDATE `qingka_wangke_huoyuan`
SET `biz_category` = 'lunwen'
WHERE LOWER(TRIM(COALESCE(`pt`, ''))) = 'yylw'
   OR LOWER(TRIM(COALESCE(`pt`, ''))) LIKE '%lunwen%';

-- 2) 常见打卡类型归类到打卡大类
UPDATE `qingka_wangke_huoyuan`
SET `biz_category` = 'daka'
WHERE LOWER(TRIM(COALESCE(`pt`, ''))) IN ('baitan', 'taishan', 'appui', 'ui');

-- 3) 其余空值兜底为网课
UPDATE `qingka_wangke_huoyuan`
SET `biz_category` = 'wangke'
WHERE `biz_category` IS NULL OR TRIM(`biz_category`) = '';

COMMIT;

-- 可选核对
SELECT `biz_category`, COUNT(*) AS `cnt`
FROM `qingka_wangke_huoyuan`
GROUP BY `biz_category`
ORDER BY `cnt` DESC;

SET FOREIGN_KEY_CHECKS = 1;
