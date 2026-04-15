package com.qingka.minimal.grzx.dlgl.mapper;

import com.qingka.minimal.grzx.dlgl.dto.DlglAddReq;
import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.time.LocalDate;
import java.time.Year;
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
    String yqm,
    DlglAddReq req
  ) {
    LinkedHashMap<String, UserColumnMeta> columns = listUserColumns();
    ensureCoreColumns(columns);

    LinkedHashMap<String, Object> values = new LinkedHashMap<>();
    String qq = trimToDefault(req == null ? null : req.getQq(), user);
    String wx = trimToDefault(req == null ? null : req.getWx(), "");
    String active = normalizeBinaryFlag(req == null ? null : asText(req.getActive()), "1");
    BigDecimal yqprice = safeDecimal(req == null ? null : req.getYqprice(), addprice);
    BigDecimal money = safeDecimal(req == null ? null : req.getMoney(), BigDecimal.ZERO);
    BigDecimal zcz = safeDecimal(req == null ? null : req.getZcz(), BigDecimal.ZERO);
    int dd = normalizeNonNegative(req == null ? null : req.getDd());
    String wxpush = trimToDefault(req == null ? null : req.getWxpush(), "");
    String kuahu = normalizeBinaryFlag(req == null ? null : req.getKuahu(), "0");
    String key = trimToDefault(req == null ? null : req.getKey(), "0");
    String czAuth = normalizeBinaryFlag(req == null ? null : req.getCzAuth(), "0");

    putIfColumnPresent(values, columns, "uuid", uuid);
    putIfColumnPresent(values, columns, "user", user);
    putIfColumnPresent(values, columns, "pass", pass);
    putIfColumnPresent(values, columns, "name", name);
    putIfColumnPresent(values, columns, "addprice", addprice);
    putIfColumnPresent(values, columns, "yqprice", yqprice);
    putIfColumnPresent(values, columns, "addtime", addtime);
    putIfColumnPresent(values, columns, "qq", qq);
    putIfColumnPresent(values, columns, "wx", wx);
    putIfColumnPresent(values, columns, "active", active);
    putIfColumnPresent(values, columns, "yqm", yqm);
    putIfColumnPresent(values, columns, "money", money);
    putIfColumnPresent(values, columns, "zcz", zcz);
    putIfColumnPresent(values, columns, "dd", dd);
    putIfColumnPresent(values, columns, "wxpush", wxpush);
    putIfColumnPresent(values, columns, "kuahu", kuahu);
    putIfColumnPresent(values, columns, "key", key);
    putIfColumnPresent(values, columns, "czAuth", czAuth);

    fillMissingRequiredColumns(values, columns, addtime);
    if (values.isEmpty()) {
      throw new IllegalStateException("用户表字段异常，无法新增代理");
    }

    StringBuilder columnSql = new StringBuilder();
    StringBuilder valueSql = new StringBuilder();
    List<Object> args = new ArrayList<>();
    for (Map.Entry<String, Object> entry : values.entrySet()) {
      if (columnSql.length() > 0) {
        columnSql.append(",");
        valueSql.append(",");
      }
      columnSql.append(quoteColumn(entry.getKey()));
      valueSql.append("?");
      args.add(entry.getValue());
    }
    String sql = "INSERT INTO qingka_wangke_user (" + columnSql + ") VALUES (" + valueSql + ")";

    KeyHolder keyHolder = new GeneratedKeyHolder();
    int updated = jdbcTemplate.update(
      conn -> {
        PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
        for (int i = 0; i < args.size(); i++) {
          ps.setObject(i + 1, args.get(i));
        }
        return ps;
      },
      keyHolder
    );
    if (updated <= 0 || keyHolder.getKey() == null) {
      return null;
    }
    return keyHolder.getKey().intValue();
  }

  private LinkedHashMap<String, UserColumnMeta> listUserColumns() {
    List<Map<String, Object>> rows = jdbcTemplate.queryForList("SHOW COLUMNS FROM qingka_wangke_user");
    LinkedHashMap<String, UserColumnMeta> columns = new LinkedHashMap<>();
    for (Map<String, Object> row : rows) {
      String name = asText(row.get("Field")).trim();
      if (name.isEmpty()) {
        continue;
      }
      String typeExpr = asText(row.get("Type")).trim().toLowerCase(Locale.ROOT);
      String dataType = typeExpr;
      int bracketIdx = dataType.indexOf('(');
      if (bracketIdx >= 0) {
        dataType = dataType.substring(0, bracketIdx);
      }
      int spaceIdx = dataType.indexOf(' ');
      if (spaceIdx >= 0) {
        dataType = dataType.substring(0, spaceIdx);
      }
      boolean nullable = "YES".equalsIgnoreCase(asText(row.get("Null")));
      boolean hasDefault = row.get("Default") != null;
      String extra = asText(row.get("Extra")).toLowerCase(Locale.ROOT);
      columns.put(
        name,
        new UserColumnMeta(
          name,
          name.toLowerCase(Locale.ROOT),
          dataType,
          nullable,
          hasDefault,
          extra.contains("auto_increment"),
          extra.contains("generated")
        )
      );
    }
    return columns;
  }

  private void ensureCoreColumns(Map<String, UserColumnMeta> columns) {
    List<String> missing = new ArrayList<>();
    if (resolveColumnName(columns, "user") == null) {
      missing.add("user");
    }
    if (resolveColumnName(columns, "pass") == null) {
      missing.add("pass");
    }
    if (resolveColumnName(columns, "name") == null) {
      missing.add("name");
    }
    if (!missing.isEmpty()) {
      throw new IllegalStateException("用户表缺少必要字段: " + String.join(",", missing));
    }
  }

  private void putIfColumnPresent(
    LinkedHashMap<String, Object> target,
    Map<String, UserColumnMeta> columns,
    String expectedColumn,
    Object value
  ) {
    String columnName = resolveColumnName(columns, expectedColumn);
    if (columnName != null) {
      target.put(columnName, value);
    }
  }

  private String resolveColumnName(Map<String, UserColumnMeta> columns, String expectedColumn) {
    if (expectedColumn == null || expectedColumn.isBlank()) {
      return null;
    }
    for (String column : columns.keySet()) {
      if (column.equalsIgnoreCase(expectedColumn)) {
        return column;
      }
    }
    return null;
  }

  private void fillMissingRequiredColumns(
    LinkedHashMap<String, Object> values,
    Map<String, UserColumnMeta> columns,
    String addtime
  ) {
    for (UserColumnMeta column : columns.values()) {
      if (values.containsKey(column.name)) {
        continue;
      }
      if (column.autoIncrement || column.generated || column.nullable || column.hasDefault) {
        continue;
      }
      values.put(column.name, defaultValueForColumn(column, addtime));
    }
  }

  private Object defaultValueForColumn(UserColumnMeta column, String addtime) {
    if ("addtime".equals(column.nameLower)) {
      return addtime;
    }
    if ("active".equals(column.nameLower)) {
      return "1";
    }
    if ("dd".equals(column.nameLower)) {
      return 0;
    }
    if ("kuahu".equals(column.nameLower) || "czauth".equals(column.nameLower)) {
      return "0";
    }
    if ("key".equals(column.nameLower)) {
      return "0";
    }
    if ("wxpush".equals(column.nameLower) || "favorite".equals(column.nameLower)) {
      return "";
    }

    switch (column.dataType) {
      case "tinyint":
      case "smallint":
      case "mediumint":
      case "int":
      case "integer":
      case "bigint":
      case "bit":
        return 0;
      case "decimal":
      case "numeric":
      case "float":
      case "double":
      case "real":
        return BigDecimal.ZERO;
      case "char":
      case "varchar":
      case "text":
      case "tinytext":
      case "mediumtext":
      case "longtext":
      case "enum":
      case "set":
        return "";
      case "json":
        return "{}";
      case "datetime":
      case "timestamp":
        return addtime;
      case "date":
        return LocalDate.now().toString();
      case "time":
        return "00:00:00";
      case "year":
        return Year.now().getValue();
      case "binary":
      case "varbinary":
      case "blob":
      case "tinyblob":
      case "mediumblob":
      case "longblob":
        return new byte[0];
      default:
        return "";
    }
  }

  private String quoteColumn(String columnName) {
    return "`" + columnName.replace("`", "``") + "`";
  }

  private String trimToDefault(String value, String defaultValue) {
    if (value == null) {
      return defaultValue;
    }
    String trimmed = value.trim();
    return trimmed.isEmpty() ? defaultValue : trimmed;
  }

  private String normalizeBinaryFlag(String value, String defaultValue) {
    String raw = trimToDefault(value, defaultValue);
    if ("1".equals(raw)) {
      return "1";
    }
    if ("0".equals(raw)) {
      return "0";
    }
    return defaultValue;
  }

  private BigDecimal safeDecimal(BigDecimal value, BigDecimal defaultValue) {
    return value == null ? defaultValue : value;
  }

  private int normalizeNonNegative(Integer value) {
    if (value == null) {
      return 0;
    }
    return Math.max(value, 0);
  }

  private String asText(Object value) {
    return value == null ? "" : String.valueOf(value);
  }

  private static final class UserColumnMeta {
    private final String name;
    private final String nameLower;
    private final String dataType;
    private final boolean nullable;
    private final boolean hasDefault;
    private final boolean autoIncrement;
    private final boolean generated;

    private UserColumnMeta(
      String name,
      String nameLower,
      String dataType,
      boolean nullable,
      boolean hasDefault,
      boolean autoIncrement,
      boolean generated
    ) {
      this.name = name;
      this.nameLower = nameLower;
      this.dataType = dataType;
      this.nullable = nullable;
      this.hasDefault = hasDefault;
      this.autoIncrement = autoIncrement;
      this.generated = generated;
    }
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
