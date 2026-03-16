SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

START TRANSACTION;

-- 仅保留“网站设置(wzsz)”和“在线商城(zxsc)”页面需要的配置键。
-- 在线商城相关键统一改为 online_ + 拼音缩写：
-- online_zdye   最低余额可使用在线商城
-- online_txsxf  提现手续费(%)
-- online_ktx    是否可提现
-- online_qykg   是否启用在线商城
-- online_txzdje 提现最低金额
-- online_txzgje 提现最高金额
DROP TEMPORARY TABLE IF EXISTS tmp_cfg_keep;
CREATE TEMPORARY TABLE tmp_cfg_keep (
  cfg_key VARCHAR(255) NOT NULL PRIMARY KEY,
  dft TEXT NULL,
  legacy_key VARCHAR(255) NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT INTO tmp_cfg_keep (cfg_key, dft, legacy_key) VALUES
('sitename', '', NULL),
('keywords', '', NULL),
('description', '', NULL),
('logo', '', NULL),
('hlogo', '', NULL),
('notice', '', NULL),
('tcgonggao', '', NULL),
('tcggkg', '1', NULL),
('ai_deepseek', '', NULL),
('tongzhidizhi', '', NULL),
('user_ktmoney', '0', NULL),
('epay_api', '', NULL),
('epay_pid', '', NULL),
('epay_key', '', NULL),
('zdpay', '0', NULL),
('zxczkg', '1', NULL),
('fllx', '0', NULL),
('api_proportion', '0', NULL),
('api_ck', '0', NULL),
('api_xd', '0', NULL),
('khyue', '0', NULL),
('qiandao_kg', '1', NULL),
('qiandao_zdmoney', '0', NULL),
('qiandao_zs', '0.10-0.50', NULL),
('epay_zs', '[]', NULL),
('epay_zs_kg', '0', NULL),
('epay_zs_mijia', '0', NULL),
('epay_zs_hdkg', '0', NULL),
('epay_zs_hdtime', '4', NULL),
('epay_zs_hdmoney', '50', NULL),
('epay_zs_hdzs', '20%-40%', NULL),
('sykg', '1', NULL),
('sjqykg', '0', NULL),
('user_yqzc', '1', NULL),
('user_htkh', '1', NULL),
('is_qqpay', '0', NULL),
('is_wxpay', '1', NULL),
('is_alipay', '1', NULL),
('flkg', '1', NULL),
('settings', '1', NULL),
('qgkg', '0', NULL),
('khkg', '1', NULL),
('online_zdye', '10', 'shop_unlock_min_balance'),
('online_txsxf', '0', 'withdraw_fee_rate'),
('online_ktx', '1', 'withdraw_enabled'),
('online_qykg', '1', 'shop_open_enabled'),
('online_txzdje', '0', 'withdraw_min_amount'),
('online_txzgje', '0', 'withdraw_max_amount');

DROP TEMPORARY TABLE IF EXISTS tmp_cfg_normalized;
CREATE TEMPORARY TABLE tmp_cfg_normalized (
  v VARCHAR(255) NOT NULL PRIMARY KEY,
  k TEXT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 兼容历史“k/v倒置”以及旧键名数据，优先读取新键，其次读取旧键。
INSERT INTO tmp_cfg_normalized (v, k)
SELECT
  t.cfg_key AS v,
  COALESCE(
    (SELECT c.k FROM qingka_wangke_config c WHERE c.v = t.cfg_key LIMIT 1),
    (SELECT c.v FROM qingka_wangke_config c WHERE c.k = t.cfg_key LIMIT 1),
    (SELECT c.k FROM qingka_wangke_config c WHERE t.legacy_key IS NOT NULL AND c.v = t.legacy_key LIMIT 1),
    (SELECT c.v FROM qingka_wangke_config c WHERE t.legacy_key IS NOT NULL AND c.k = t.legacy_key LIMIT 1),
    t.dft
  ) AS k
FROM tmp_cfg_keep t;

-- 回写标准结构（v=配置键, k=配置值）
REPLACE INTO qingka_wangke_config (v, k)
SELECT v, k FROM tmp_cfg_normalized;

-- 仅保留白名单键，其他字段全部删除
DELETE FROM qingka_wangke_config
WHERE v NOT IN (SELECT cfg_key FROM tmp_cfg_keep);

DROP TEMPORARY TABLE IF EXISTS tmp_cfg_normalized;
DROP TEMPORARY TABLE IF EXISTS tmp_cfg_keep;

COMMIT;
SET FOREIGN_KEY_CHECKS = 1;
