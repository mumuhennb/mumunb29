/*
  11_在线商城游客令牌可视化配置补齐.sql

  目标：
  1) 为“网站设置 -> 在线商城”可视化页签补齐游客令牌配置键；
  2) 修复密钥与 TTL 的无效值，避免保存后令牌功能异常。
*/

-- 1) 商城令牌密钥：不存在则创建；为空或长度不足 16 则重置随机密钥
INSERT INTO qingka_wangke_config (v, k)
SELECT 'public_shop_token_secret', LOWER(REPLACE(CONCAT(UUID(), UUID()), '-', ''))
WHERE NOT EXISTS (
  SELECT 1 FROM qingka_wangke_config WHERE v = 'public_shop_token_secret'
);

UPDATE qingka_wangke_config
SET k = LOWER(REPLACE(CONCAT(UUID(), UUID()), '-', ''))
WHERE v = 'public_shop_token_secret'
  AND (k IS NULL OR TRIM(k) = '' OR CHAR_LENGTH(TRIM(k)) < 16);

-- 2) shop_token 有效期（秒）：默认 7200，最小 600
INSERT INTO qingka_wangke_config (v, k)
SELECT 'public_shop_token_ttl_sec', '7200'
WHERE NOT EXISTS (
  SELECT 1 FROM qingka_wangke_config WHERE v = 'public_shop_token_ttl_sec'
);

UPDATE qingka_wangke_config
SET k = '7200'
WHERE v = 'public_shop_token_ttl_sec'
  AND (
    k IS NULL
    OR TRIM(k) = ''
    OR TRIM(k) NOT REGEXP '^[0-9]+$'
    OR CAST(TRIM(k) AS UNSIGNED) < 600
  );

-- 3) query_token 有效期（秒）：默认 259200（3天），最小 1800
INSERT INTO qingka_wangke_config (v, k)
SELECT 'public_query_token_ttl_sec', '259200'
WHERE NOT EXISTS (
  SELECT 1 FROM qingka_wangke_config WHERE v = 'public_query_token_ttl_sec'
);

UPDATE qingka_wangke_config
SET k = '259200'
WHERE v = 'public_query_token_ttl_sec'
  AND (
    k IS NULL
    OR TRIM(k) = ''
    OR TRIM(k) NOT REGEXP '^[0-9]+$'
    OR CAST(TRIM(k) AS UNSIGNED) < 1800
  );

-- 4) 执行后检查
SELECT v, k
FROM qingka_wangke_config
WHERE v IN (
  'public_shop_token_secret',
  'public_shop_token_ttl_sec',
  'public_query_token_ttl_sec'
)
ORDER BY v;
