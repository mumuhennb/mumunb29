package com.qingka.minimal.zxcz.zxsc.mapper;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class ZxscMap {
  private final JdbcTemplate jdbcTemplate;

  public ZxscMap(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  public Map<String, Object> selectUserByUid(Integer uid) {
    String sql = """
      SELECT uid, `user`, name, money, yqm
      FROM qingka_wangke_user
      WHERE uid = ?
      LIMIT 1
      """;
    List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql, uid);
    return rows.isEmpty() ? null : rows.get(0);
  }

  public Map<String, Object> selectShopSettingByUid(Integer uid) {
    String sql = """
      SELECT uid, yqm, shop_name, shop_notice, template, open_status, settle_mode, tx_account,
             pay_api_url, pay_pid, pay_key, pay_methods, remark
      FROM qingka_wangke_shop_shezhi
      WHERE uid = ?
      LIMIT 1
      """;
    List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql, uid);
    return rows.isEmpty() ? null : rows.get(0);
  }

  public int insertDefaultShopSetting(Integer uid, String yqm) {
    String sql = """
      INSERT INTO qingka_wangke_shop_shezhi
      (uid, yqm, shop_name, shop_notice, template, open_status, settle_mode, tx_account,
       pay_api_url, pay_pid, pay_key, pay_methods, remark, created_at, updated_at)
      VALUES (?, ?, '在线商城', '', 1, 1, 'merchant', '', '', '', '', 'wxpay,alipay', '', NOW(), NOW())
      """;
    return jdbcTemplate.update(sql, uid, yqm);
  }

  public int updateShopSetting(
    Integer uid,
    String shopNotice,
    Integer template,
    String settleMode,
    String txAccount,
    String payApiUrl,
    String payPid,
    String payKey,
    String payMethods
  ) {
    String sql = """
      UPDATE qingka_wangke_shop_shezhi
      SET shop_notice = ?,
          template = ?,
          settle_mode = ?,
          tx_account = ?,
          pay_api_url = ?,
          pay_pid = ?,
          pay_key = ?,
          pay_methods = ?,
          updated_at = NOW()
      WHERE uid = ?
      """;
    return jdbcTemplate.update(
      sql,
      shopNotice,
      template,
      settleMode,
      txAccount,
      payApiUrl,
      payPid,
      payKey,
      payMethods,
      uid
    );
  }

  public long countYqmInShop(String yqm) {
    Long total = jdbcTemplate.queryForObject(
      "SELECT COUNT(1) FROM qingka_wangke_shop_shezhi WHERE yqm = ?",
      Long.class,
      yqm
    );
    return total == null ? 0L : total;
  }

  public int updateYqm(Integer uid, String yqm) {
    String sql = "UPDATE qingka_wangke_shop_shezhi SET yqm = ?, updated_at = NOW() WHERE uid = ?";
    return jdbcTemplate.update(sql, yqm, uid);
  }

  public String findConfigValue(String key) {
    String sql = "SELECT `k`, `v` FROM qingka_wangke_config WHERE `k` = ? OR `v` = ? LIMIT 1";
    List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql, key, key);
    if (rows.isEmpty()) {
      return null;
    }
    Map<String, Object> row = rows.get(0);
    String k = row.get("k") == null ? null : String.valueOf(row.get("k")).trim();
    String v = row.get("v") == null ? null : String.valueOf(row.get("v")).trim();
    if (key.equals(k)) {
      return v;
    }
    if (key.equals(v)) {
      return k;
    }
    return v;
  }

  public int countEnabledGoods(Integer uid) {
    Integer total = jdbcTemplate.queryForObject(
      "SELECT COUNT(*) FROM qingka_wangke_shop_goods WHERE uid = ? AND status = 1",
      Integer.class,
      uid
    );
    return total == null ? 0 : total;
  }

  public int countTodayOrders(Integer uid) {
    Integer total = jdbcTemplate.queryForObject(
      "SELECT COUNT(*) FROM qingka_wangke_shop_order WHERE merchant_uid = ? AND DATE(create_time) = CURDATE()",
      Integer.class,
      uid
    );
    return total == null ? 0 : total;
  }

  public int countTotalOrders(Integer uid) {
    Integer total = jdbcTemplate.queryForObject(
      "SELECT COUNT(*) FROM qingka_wangke_shop_order WHERE merchant_uid = ?",
      Integer.class,
      uid
    );
    return total == null ? 0 : total;
  }

  public Map<String, Object> selectWallet(Integer uid) {
    String sql = "SELECT uid, withdrawable, frozen, total_income FROM qingka_wangke_shop_wallet WHERE uid = ? LIMIT 1";
    List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql, uid);
    return rows.isEmpty() ? null : rows.get(0);
  }

  public int ensureWallet(Integer uid) {
    String sql = """
      INSERT INTO qingka_wangke_shop_wallet(uid, withdrawable, frozen, total_income, created_at, updated_at)
      VALUES (?, 0, 0, 0, NOW(), NOW())
      ON DUPLICATE KEY UPDATE uid = uid
      """;
    return jdbcTemplate.update(sql, uid);
  }

  public int freezeWalletMoney(Integer uid, BigDecimal amount) {
    String sql = """
      UPDATE qingka_wangke_shop_wallet
      SET withdrawable = withdrawable - ?,
          frozen = frozen + ?,
          updated_at = NOW()
      WHERE uid = ?
        AND withdrawable >= ?
      """;
    return jdbcTemplate.update(sql, amount, amount, uid, amount);
  }

  public int insertWithdraw(
    Integer uid,
    BigDecimal amount,
    BigDecimal feeRate,
    BigDecimal feeAmount,
    BigDecimal netAmount,
    String type,
    String account,
    String remark
  ) {
    String sql = """
      INSERT INTO qingka_wangke_shop_withdraw
      (uid, amount, fee_rate, fee_amount, net_amount, type, account, status, remark, created_at, updated_at)
      VALUES (?, ?, ?, ?, ?, ?, ?, 0, ?, NOW(), NOW())
      """;
    return jdbcTemplate.update(sql, uid, amount, feeRate, feeAmount, netAmount, type, account, remark);
  }
}
