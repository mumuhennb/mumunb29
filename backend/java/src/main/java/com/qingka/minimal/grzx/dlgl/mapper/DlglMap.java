package com.qingka.minimal.grzx.dlgl.mapper;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class DlglMap {
  private final JdbcTemplate jdbcTemplate;

  public DlglMap(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  public Map<String, Object> selectUserByUid(Integer uid) {
    List<Map<String, Object>> rows = jdbcTemplate.queryForList(
      "SELECT uid,uuid,user,name,pass,money,zcz,addprice,active,qq,`key` AS api_key,yqm,addtime,endtime,`czAuth` AS cz_auth,kuahu FROM qingka_wangke_user WHERE uid=? LIMIT 1",
      uid
    );
    return rows.isEmpty() ? null : rows.get(0);
  }

  public long countByUser(String user) {
    Long total = jdbcTemplate.queryForObject(
      "SELECT COUNT(*) FROM qingka_wangke_user WHERE `user` = ?",
      Long.class,
      user
    );
    return total == null ? 0L : total;
  }

  public long countByName(String name) {
    Long total = jdbcTemplate.queryForObject(
      "SELECT COUNT(*) FROM qingka_wangke_user WHERE name = ?",
      Long.class,
      name
    );
    return total == null ? 0L : total;
  }

  public long countInviteCode(String yqm, Integer excludeUid) {
    String sql = "SELECT COUNT(*) FROM qingka_wangke_user WHERE yqm = ?";
    List<Object> args = new ArrayList<>();
    args.add(yqm);
    if (excludeUid != null) {
      sql += " AND uid <> ?";
      args.add(excludeUid);
    }
    Long total = jdbcTemplate.queryForObject(sql, Long.class, args.toArray());
    return total == null ? 0L : total;
  }

  public String findConfigValue(String key) {
    String sql =
      "SELECT COALESCE((SELECT `k` FROM qingka_wangke_config WHERE `v` = ? LIMIT 1),(SELECT `v` FROM qingka_wangke_config WHERE `k` = ? LIMIT 1))";
    List<String> rows = jdbcTemplate.query(sql, (rs, rowNum) -> rs.getString(1), key, key);
    if (rows.isEmpty()) {
      return null;
    }
    return rows.get(0);
  }

  public List<Map<String, Object>> listLevels(BigDecimal minRate) {
    return jdbcTemplate.queryForList(
      "SELECT sort,name,rate,money FROM qingka_wangke_dengji WHERE status='1' AND CAST(IFNULL(rate,0) AS DECIMAL(12,2)) >= ? ORDER BY sort ASC,CAST(IFNULL(rate,0) AS DECIMAL(12,2)) ASC",
      minRate
    );
  }

  public Map<String, Object> findLevelByRate(BigDecimal rate, String feeColumn) {
    if (!"addkf".equals(feeColumn) && !"gjkf".equals(feeColumn)) {
      return null;
    }
    String sql =
      "SELECT sort,name,rate,money FROM qingka_wangke_dengji WHERE CAST(IFNULL(rate,0) AS DECIMAL(12,2))=? AND "
        + feeColumn
        + "='1' LIMIT 1";
    List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql, rate);
    return rows.isEmpty() ? null : rows.get(0);
  }

  public long countAgents(String whereSql, List<Object> whereArgs) {
    String sql = "SELECT COUNT(*) FROM qingka_wangke_user u" + whereSql;
    Long total = jdbcTemplate.queryForObject(sql, Long.class, whereArgs.toArray());
    return total == null ? 0L : total;
  }

  public List<Map<String, Object>> listAgents(String whereSql, List<Object> whereArgs, int offset, int size) {
    List<Object> args = new ArrayList<>(whereArgs);
    args.add(offset);
    args.add(size);
    String sql =
      "SELECT u.uid,u.uuid,u.active,u.user,u.name,u.qq,u.money,u.addprice,"
        + "(SELECT COUNT(*) FROM qingka_wangke_order o WHERE o.uid=u.uid) AS dd,"
        + "(SELECT COUNT(*) FROM qingka_wangke_user c WHERE c.uuid=u.uid) AS dl_num,"
        + "u.`key` AS api_key,u.yqm,u.zcz,u.addtime,u.endtime,u.`czAuth` AS cz_auth "
        + "FROM qingka_wangke_user u"
        + whereSql
        + " ORDER BY u.uid DESC LIMIT ?,?";
    return jdbcTemplate.queryForList(sql, args.toArray());
  }

  public Integer insertAgent(
    Integer uuid,
    String user,
    String pass,
    String name,
    BigDecimal addprice,
    String addtime,
    String yqm
  ) {
    String sql =
      "INSERT INTO qingka_wangke_user (uuid,`user`,pass,name,addprice,yqprice,addtime,qq,wx,active,yqm,money,zcz)"
        + " VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)";
    KeyHolder keyHolder = new GeneratedKeyHolder();
    int updated = jdbcTemplate.update(
      conn -> {
        PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
        ps.setObject(1, uuid);
        ps.setString(2, user);
        ps.setString(3, pass);
        ps.setString(4, name);
        ps.setBigDecimal(5, addprice);
        ps.setBigDecimal(6, addprice);
        ps.setString(7, addtime);
        ps.setString(8, "123456");
        ps.setString(9, "123456");
        ps.setString(10, "1");
        ps.setString(11, yqm);
        ps.setBigDecimal(12, BigDecimal.ZERO);
        ps.setBigDecimal(13, BigDecimal.ZERO);
        return ps;
      },
      keyHolder
    );
    if (updated <= 0 || keyHolder.getKey() == null) {
      return null;
    }
    return keyHolder.getKey().intValue();
  }

  public int updateMoneySubtract(Integer uid, BigDecimal amount) {
    return jdbcTemplate.update(
      "UPDATE qingka_wangke_user SET money = CAST(IFNULL(money,0) AS DECIMAL(12,2)) - ? WHERE uid = ? LIMIT 1",
      amount,
      uid
    );
  }

  public int updateMoneyAddAndRecharge(Integer uid, BigDecimal amount) {
    return jdbcTemplate.update(
      "UPDATE qingka_wangke_user SET money = CAST(IFNULL(money,0) AS DECIMAL(12,2)) + ?, zcz = CAST(IFNULL(zcz,0) AS DECIMAL(12,2)) + ? WHERE uid = ? LIMIT 1",
      amount,
      amount,
      uid
    );
  }

  public int updateMoneyAdd(Integer uid, BigDecimal amount) {
    return jdbcTemplate.update(
      "UPDATE qingka_wangke_user SET money = CAST(IFNULL(money,0) AS DECIMAL(12,2)) + ? WHERE uid = ? LIMIT 1",
      amount,
      uid
    );
  }

  public int updateRateAndMoney(Integer uid, BigDecimal addprice, BigDecimal money) {
    return jdbcTemplate.update(
      "UPDATE qingka_wangke_user SET addprice = ?, money = ? WHERE uid = ? LIMIT 1",
      addprice,
      money,
      uid
    );
  }

  public int updateApiKey(Integer uid, String apiKey) {
    return jdbcTemplate.update(
      "UPDATE qingka_wangke_user SET `key` = ? WHERE uid = ? LIMIT 1",
      apiKey,
      uid
    );
  }

  public int updateInviteCode(Integer uid, String yqm) {
    return jdbcTemplate.update(
      "UPDATE qingka_wangke_user SET yqm = ? WHERE uid = ? LIMIT 1",
      yqm,
      uid
    );
  }

  public int updateCzAuth(Integer uid, int auth) {
    return jdbcTemplate.update(
      "UPDATE qingka_wangke_user SET `czAuth` = ? WHERE uid = ? LIMIT 1",
      String.valueOf(auth),
      uid
    );
  }

  public int updatePassword(Integer uid, String pass) {
    return jdbcTemplate.update(
      "UPDATE qingka_wangke_user SET pass = ? WHERE uid = ? LIMIT 1",
      pass,
      uid
    );
  }

  public int updateActive(Integer uid, int active) {
    return jdbcTemplate.update(
      "UPDATE qingka_wangke_user SET active = ? WHERE uid = ? LIMIT 1",
      String.valueOf(active),
      uid
    );
  }

  public int deleteUser(Integer uid) {
    return jdbcTemplate.update("DELETE FROM qingka_wangke_user WHERE uid = ? LIMIT 1", uid);
  }

  public boolean hasAnyRole(Integer uid, Collection<String> roleKeys) {
    if (uid == null || uid <= 0 || roleKeys == null || roleKeys.isEmpty()) {
      return false;
    }
    List<String> safeKeys = new ArrayList<>();
    for (String key : roleKeys) {
      if (key == null) continue;
      String value = key.trim();
      if (!value.isEmpty()) {
        safeKeys.add(value);
      }
    }
    if (safeKeys.isEmpty()) {
      return false;
    }

    String placeholders = String.join(",", java.util.Collections.nCopies(safeKeys.size(), "?"));
    List<Object> args = new ArrayList<>();
    args.add(uid);
    args.addAll(safeKeys);
    String sql =
      "SELECT COUNT(1) FROM qingka_wangke_user_role ur "
        + "JOIN qingka_wangke_role r ON r.id = ur.role_id "
        + "WHERE ur.uid = ? AND r.status = 1 AND r.enabled = 1 "
        + "AND r.role_key IN (" + placeholders + ")";
    Long total = jdbcTemplate.queryForObject(sql, Long.class, args.toArray());
    return total != null && total > 0;
  }

  public Map<String, Object> selectAgentDetail(Integer uid) {
    List<Map<String, Object>> rows = jdbcTemplate.queryForList(
      "SELECT u.uid,u.uuid,u.active,u.user,u.name,u.qq,u.money,u.addprice,"
        + "(SELECT COUNT(*) FROM qingka_wangke_order o WHERE o.uid=u.uid) AS dd,"
        + "(SELECT COUNT(*) FROM qingka_wangke_user c WHERE c.uuid=u.uid) AS dl_num,"
        + "u.`key` AS api_key,u.yqm,u.zcz,u.addtime,u.endtime,u.`czAuth` AS cz_auth,"
        + "p.user AS parent_user,p.name AS parent_name "
        + "FROM qingka_wangke_user u "
        + "LEFT JOIN qingka_wangke_user p ON p.uid=u.uuid "
        + "WHERE u.uid = ? LIMIT 1",
      uid
    );
    return rows.isEmpty() ? null : rows.get(0);
  }

}
