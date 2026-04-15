/*
  10_在线商城游客令牌鉴权配置.sql

  目标：
  1) 为游客商城 shop_token / query_token 提供服务端签名密钥；
  2) 设置默认 token 过期时间；
  3) 兼容已存在配置（不覆盖已有有效值）。
*/

-- 1) 初始化/修复令牌密钥（长度不足 16 或空值会自动重置）
INSERT INTO qingka_wangke_config (v, k)
SELECT 'public_shop_token_secret', LOWER(REPLACE(CONCAT(UUID(), UUID()), '-', ''))
WHERE NOT EXISTS (
  SELECT 1 FROM qingka_wangke_config WHERE v = 'public_shop_token_secret'
);

UPDATE qingka_wangke_config
SET k = LOWER(REPLACE(CONCAT(UUID(), UUID()), '-', ''))
WHERE v = 'public_shop_token_secret'
  AND (k IS NULL OR TRIM(k) = '' OR CHAR_LENGTH(TRIM(k)) < 16);

-- 2) 游客商城 shop_token 默认 2 小时
INSERT INTO qingka_wangke_config (v, k)
SELECT 'public_shop_token_ttl_sec', '7200'
WHERE NOT EXISTS (
  SELECT 1 FROM qingka_wangke_config WHERE v = 'public_shop_token_ttl_sec'
);

-- 3) 订单 query_token 默认 3 天
INSERT INTO qingka_wangke_config (v, k)
SELECT 'public_query_token_ttl_sec', '259200'
WHERE NOT EXISTS (
  SELECT 1 FROM qingka_wangke_config WHERE v = 'public_query_token_ttl_sec'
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

