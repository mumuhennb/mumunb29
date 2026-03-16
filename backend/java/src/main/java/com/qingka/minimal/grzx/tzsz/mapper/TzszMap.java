package com.qingka.minimal.grzx.tzsz.mapper;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class TzszMap {
  private static final Set<String> USER_UPDATABLE_COLUMNS = Set.of(
    "user_settings",
    "wxshowdoc",
    "email",
    "tg_bot_token",
    "tg_chat_id"
  );

  private final JdbcTemplate jdbcTemplate;

  public TzszMap(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  public boolean hasUserColumn(String columnName) {
    String sql = """
      SELECT COUNT(1)
      FROM information_schema.COLUMNS
      WHERE TABLE_SCHEMA = DATABASE()
        AND TABLE_NAME = 'qingka_wangke_user'
        AND COLUMN_NAME = ?
      """;
    Long count = jdbcTemplate.queryForObject(sql, Long.class, columnName);
    return count != null && count > 0L;
  }

  public Map<String, Object> selectUserByUid(
    Integer uid,
    boolean includeUserSettings,
    boolean includeTgBotToken,
    boolean includeTgChatId
  ) {
    List<String> columns = new ArrayList<>();
    columns.add("uid");
    columns.add("`user` AS user");
    columns.add("email");
    columns.add("wxshowdoc");
    columns.add(includeUserSettings ? "user_settings" : "NULL AS user_settings");
    columns.add(includeTgBotToken ? "tg_bot_token AS tgBotToken" : "NULL AS tgBotToken");
    columns.add(includeTgChatId ? "tg_chat_id AS tgChatId" : "NULL AS tgChatId");

    String sql = "SELECT " + String.join(", ", columns) + " FROM qingka_wangke_user WHERE uid = ? LIMIT 1";
    List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql, uid);
    if (rows.isEmpty()) {
      return null;
    }
    return rows.get(0);
  }

  public int updateUserByUid(Integer uid, Map<String, Object> updates) {
    if (updates == null || updates.isEmpty()) {
      return 0;
    }

    List<String> clauses = new ArrayList<>();
    List<Object> args = new ArrayList<>();
    Set<String> touchedColumns = new LinkedHashSet<>();

    for (Map.Entry<String, Object> entry : updates.entrySet()) {
      String column = entry.getKey();
      if (!USER_UPDATABLE_COLUMNS.contains(column) || touchedColumns.contains(column)) {
        continue;
      }
      clauses.add(column + " = ?");
      args.add(entry.getValue());
      touchedColumns.add(column);
    }

    if (clauses.isEmpty()) {
      return 0;
    }

    String sql = "UPDATE qingka_wangke_user SET " + String.join(", ", clauses) + " WHERE uid = ?";
    args.add(uid);
    return jdbcTemplate.update(sql, args.toArray());
  }

  public List<Map<String, Object>> selectNotifyEmailAccounts() {
    return jdbcTemplate.queryForList(
      "SELECT * FROM qingka_wangke_tzzh WHERE status=1 AND channel_type='email' ORDER BY weight DESC,sort ASC,id ASC"
    );
  }

  public int markNotifyEmailAccountSuccess(Long accountId, String dailyResetDate) {
    String sql = """
      UPDATE qingka_wangke_tzzh
      SET daily_sent=IFNULL(daily_sent,0)+1,
          daily_reset_date=?,
          fail_streak=0,
          cooldown_until=NULL,
          last_used_at=NOW(),
          last_success_at=NOW(),
          last_error=NULL,
          updated_at=NOW()
      WHERE id=?
      """;
    return jdbcTemplate.update(sql, dailyResetDate, accountId);
  }

  public int markNotifyEmailAccountFail(Long accountId, int failStreak, String cooldownUntil, String errorMsg) {
    String sql = """
      UPDATE qingka_wangke_tzzh
      SET fail_streak=?,
          cooldown_until=?,
          last_error=?,
          last_fail_at=NOW(),
          last_used_at=NOW(),
          updated_at=NOW()
      WHERE id=?
      """;
    return jdbcTemplate.update(sql, failStreak, cooldownUntil, errorMsg, accountId);
  }
}
