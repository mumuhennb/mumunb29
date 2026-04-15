package com.qingka.minimal.grzx.grzy.mapper;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Repository
public class GrzyMap {
  private static final Set<String> PROFILE_UPDATE_COLUMNS = Set.of(
    "name",
    "pass",
    "yqprice",
    "qq",
    "wx",
    "tg_bot_token",
    "tg_chat_id",
    "notice",
    "email",
    "wxshowdoc"
  );

  private final JdbcTemplate jdbcTemplate;

  public GrzyMap(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  public Map<String, Object> selectInfoByUid(Integer uid) {
    String sql = """
      SELECT
        uid,
        uuid,
        user,
        name,
        money,
        zcz,
        addprice,
        `key` AS `key`,
        yqm,
        yqprice,
        notice,
        notice AS my_notice,
        addtime,
        endtime,
        ip,
        active,
        qq,
        wx,
        wxshowdoc,
        tg_bot_token AS tgBotToken,
        tg_chat_id AS tgChatId,
        email
      FROM qingka_wangke_user
      WHERE uid = ?
      LIMIT 1
      """;
    List<Map<String, Object>> list = jdbcTemplate.queryForList(sql, uid);
    if (list.isEmpty()) {
      return null;
    }
    return list.get(0);
  }

  public int updateProfileByUid(Integer uid, Map<String, Object> updates) {
    if (updates == null || updates.isEmpty()) {
      return 0;
    }

    List<String> columns = new ArrayList<>();
    List<Object> args = new ArrayList<>();
    for (Map.Entry<String, Object> entry : updates.entrySet()) {
      String column = entry.getKey();
      if (!PROFILE_UPDATE_COLUMNS.contains(column)) {
        continue;
      }
      columns.add(column + " = ?");
      args.add(entry.getValue());
    }

    if (columns.isEmpty()) {
      return 0;
    }

    String sql = "UPDATE qingka_wangke_user SET "
      + String.join(", ", columns)
      + " WHERE uid = ?";
    args.add(uid);
    return jdbcTemplate.update(sql, args.toArray());
  }

  public String selectPasswordByUid(Integer uid) {
    String sql = "SELECT pass FROM qingka_wangke_user WHERE uid = ? LIMIT 1";
    List<String> list = jdbcTemplate.query(sql, (rs, rowNum) -> rs.getString("pass"), uid);
    if (list.isEmpty()) {
      return null;
    }
    return list.get(0);
  }

  public String selectConfigValue(String key) {
    String sql = """
      SELECT COALESCE(
        (SELECT `k` FROM qingka_wangke_config WHERE `v` = ? LIMIT 1),
        (SELECT `v` FROM qingka_wangke_config WHERE `k` = ? LIMIT 1)
      )
      """;
    List<String> list = jdbcTemplate.query(sql, (rs, rowNum) -> rs.getString(1), key, key);
    if (list.isEmpty()) {
      return "";
    }
    String value = list.get(0);
    return value == null ? "" : value.trim();
  }

  public int updatePasswordByUid(Integer uid, String password) {
    String sql = "UPDATE qingka_wangke_user SET pass = ? WHERE uid = ?";
    return jdbcTemplate.update(sql, password, uid);
  }

  public int updateParentUidByUid(Integer uid, Integer parentUid) {
    String sql = "UPDATE qingka_wangke_user SET uuid = ? WHERE uid = ?";
    return jdbcTemplate.update(sql, parentUid, uid);
  }

  public int updateApiKeyByUid(Integer uid, String apiKey) {
    String sql = "UPDATE qingka_wangke_user SET `key` = ? WHERE uid = ?";
    return jdbcTemplate.update(sql, apiKey, uid);
  }

  public int decreaseMoneyByUid(Integer uid, BigDecimal amount) {
    String sql = """
      UPDATE qingka_wangke_user
      SET money = CAST(IFNULL(money, 0) AS DECIMAL(18, 6)) - ?
      WHERE uid = ?
        AND CAST(IFNULL(money, 0) AS DECIMAL(18, 6)) >= ?
      """;
    return jdbcTemplate.update(sql, amount, uid, amount);
  }

  public int updateInviteCodeByUid(Integer uid, String inviteCode) {
    String sql = "UPDATE qingka_wangke_user SET yqm = ? WHERE uid = ?";
    return jdbcTemplate.update(sql, inviteCode, uid);
  }

  public int updateInviteCodeByUidIfUnique(Integer uid, String inviteCode) {
    String sql = """
      UPDATE qingka_wangke_user
      SET yqm = ?
      WHERE uid = ?
        AND (
          SELECT COUNT(1)
          FROM qingka_wangke_user
          WHERE yqm = ?
            AND uid <> ?
        ) = 0
      """;
    return jdbcTemplate.update(sql, inviteCode, uid, inviteCode, uid);
  }

  public long countByInviteCode(String inviteCode) {
    String sql = "SELECT COUNT(1) FROM qingka_wangke_user WHERE yqm = ?";
    Long total = jdbcTemplate.queryForObject(sql, Long.class, inviteCode);
    return total == null ? 0L : total;
  }

  public boolean hasSuperRole(Integer uid) {
    if (uid == null || uid <= 0) {
      return false;
    }
    String sql = """
      SELECT COUNT(1)
      FROM qingka_wangke_user_role ur
      JOIN qingka_wangke_role r ON r.id = ur.role_id
      WHERE ur.uid = ?
        AND r.status = 1
        AND r.enabled = 1
        AND UPPER(TRIM(IFNULL(r.role_key, ''))) IN ('R_SUPER', 'SUPER')
      """;
    Integer total = jdbcTemplate.queryForObject(sql, Integer.class, uid);
    return total != null && total > 0;
  }

  public Map<String, Object> normalizeInfoPayload(Map<String, Object> raw) {
    if (raw == null) {
      return null;
    }
    Map<String, Object> payload = new LinkedHashMap<>();
    payload.put("uid", read(raw, "uid"));
    payload.put("uuid", read(raw, "uuid"));
    payload.put("user", read(raw, "user"));
    payload.put("name", read(raw, "name"));
    payload.put("money", read(raw, "money"));
    payload.put("zcz", read(raw, "zcz"));
    payload.put("addprice", read(raw, "addprice"));
    payload.put("key", read(raw, "key"));
    payload.put("yqm", read(raw, "yqm"));
    payload.put("yqprice", read(raw, "yqprice"));
    payload.put("notice", read(raw, "notice"));
    payload.put("my_notice", read(raw, "my_notice"));
    payload.put("qq", read(raw, "qq"));
    payload.put("wx", read(raw, "wx"));
    payload.put("wxshowdoc", read(raw, "wxshowdoc"));
    payload.put("tgBotToken", read(raw, "tgBotToken", "tg_bot_token"));
    payload.put("tgChatId", read(raw, "tgChatId", "tg_chat_id"));
    payload.put("email", read(raw, "email"));
    payload.put("addtime", read(raw, "addtime"));
    payload.put("endtime", read(raw, "endtime"));
    payload.put("ip", read(raw, "ip"));
    payload.put("active", read(raw, "active"));
    return payload;
  }

  private Object read(Map<String, Object> raw, String... keys) {
    for (String key : keys) {
      if (raw.containsKey(key)) {
        return raw.get(key);
      }
      for (Map.Entry<String, Object> entry : raw.entrySet()) {
        if (entry.getKey() != null && entry.getKey().equalsIgnoreCase(key)) {
          return entry.getValue();
        }
      }
    }
    return null;
  }
}
