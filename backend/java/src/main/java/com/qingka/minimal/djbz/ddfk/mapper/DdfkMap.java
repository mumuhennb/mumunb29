package com.qingka.minimal.djbz.ddfk.mapper;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

@Repository("djbzDdfkMap")
public class DdfkMap {
  private final JdbcTemplate jdbcTemplate;
  private volatile PriorityStoreMode priorityStoreMode;

  public DdfkMap(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  public long countList(Integer currentUid, boolean admin, String keyword, String state, String region, Integer uid) {
    SqlAndArgs where = buildListWhere(currentUid, admin, keyword, state, region, uid);
    String sql = "SELECT COUNT(*) FROM qingka_wangke_gongdan g " + where.sql;
    Long out = jdbcTemplate.queryForObject(sql, Long.class, where.args.toArray());
    return out == null ? 0L : out;
  }

  public List<Map<String, Object>> listPage(
    Integer currentUid,
    boolean admin,
    String keyword,
    String state,
    String region,
    Integer uid,
    int offset,
    int size
  ) {
    SqlAndArgs where = buildListWhere(currentUid, admin, keyword, state, region, uid);
    String sql =
      "SELECT g.gid,g.uid,g.assignee,g.region,g.priority,g.title,g.content,g.state,g.addtime,g.created_at,g.updated_at," +
      "g.last_message_at,g.last_message_from,g.last_snippet,g.closed_at,g.close_reason,g.unread_user,g.unread_agent," +
      "g.last_read_user_at,g.last_read_agent_at,g.version,g.oid,g.tags,g.chat,g.images," +
      "u.name AS user_name,u.user AS user_account,u.qq AS user_qq " +
      "FROM qingka_wangke_gongdan g " +
      "LEFT JOIN qingka_wangke_user u ON u.uid = g.uid " +
      where.sql +
      " ORDER BY COALESCE(g.last_message_at, g.updated_at, g.created_at, g.addtime) DESC, g.gid DESC LIMIT ?, ?";

    List<Object> args = new ArrayList<>(where.args);
    args.add(Math.max(0, offset));
    args.add(Math.max(1, size));
    return jdbcTemplate.queryForList(sql, args.toArray());
  }

  public Map<String, Object> byId(Integer gid) {
    String sql =
      "SELECT g.gid,g.uid,g.assignee,g.region,g.priority,g.title,g.content,g.state,g.addtime,g.created_at,g.updated_at," +
      "g.last_message_at,g.last_message_from,g.last_snippet,g.closed_at,g.close_reason,g.unread_user,g.unread_agent," +
      "g.last_read_user_at,g.last_read_agent_at,g.version,g.oid,g.tags,g.chat,g.images," +
      "u.name AS user_name,u.user AS user_account,u.qq AS user_qq " +
      "FROM qingka_wangke_gongdan g " +
      "LEFT JOIN qingka_wangke_user u ON u.uid = g.uid " +
      "WHERE g.gid = ? LIMIT 1";
    List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql, gid);
    return rows.isEmpty() ? null : rows.get(0);
  }

  public Integer insertTicket(
    Integer uid,
    String title,
    String region,
    String content,
    String oid,
    String priority,
    String state,
    String now,
    String lastMessageFrom,
    String lastSnippet,
    String chatJson,
    String imagesJson,
    int unreadUser,
    int unreadAgent
  ) {
    String sql =
      "INSERT INTO qingka_wangke_gongdan(" +
      "uid,assignee,region,priority,title,content,state,addtime,created_at,updated_at,last_message_at,last_message_from,last_snippet," +
      "closed_at,close_reason,unread_user,unread_agent,last_read_user_at,last_read_agent_at,version,oid,tags,chat,images" +
      ") VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)";

    KeyHolder keyHolder = new GeneratedKeyHolder();
    jdbcTemplate.update(
      conn -> {
        PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
        ps.setInt(1, uid == null ? 0 : uid);
        ps.setObject(2, null);
        ps.setString(3, region);
        ps.setString(4, adaptPriorityForStorage(priority));
        ps.setString(5, title);
        ps.setString(6, content);
        ps.setString(7, state);
        ps.setString(8, now);
        ps.setString(9, now);
        ps.setString(10, now);
        ps.setString(11, now);
        ps.setString(12, lastMessageFrom);
        ps.setString(13, lastSnippet);
        ps.setObject(14, null);
        ps.setObject(15, null);
        ps.setInt(16, Math.max(0, unreadUser));
        ps.setInt(17, Math.max(0, unreadAgent));
        ps.setObject(18, null);
        ps.setObject(19, null);
        ps.setInt(20, 0);
        ps.setString(21, oid);
        ps.setObject(22, null);
        ps.setString(23, chatJson);
        ps.setString(24, imagesJson);
        return ps;
      },
      keyHolder
    );
    Number key = keyHolder.getKey();
    return key == null ? null : key.intValue();
  }

  private String adaptPriorityForStorage(String priority) {
    String normalizedZh = normalizePriorityToZh(priority);
    PriorityStoreMode mode = resolvePriorityStoreMode();
    return switch (mode) {
      case EN -> zhToEnPriority(normalizedZh);
      case NUMERIC -> zhToNumericPriority(normalizedZh);
      case ZH -> normalizedZh;
    };
  }

  private PriorityStoreMode resolvePriorityStoreMode() {
    PriorityStoreMode cached = priorityStoreMode;
    if (cached != null) {
      return cached;
    }
    synchronized (this) {
      if (priorityStoreMode != null) {
        return priorityStoreMode;
      }
      PriorityStoreMode detected = PriorityStoreMode.ZH;
      try {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
          "SELECT data_type,column_type FROM information_schema.columns " +
          "WHERE table_schema=DATABASE() AND table_name='qingka_wangke_gongdan' AND column_name='priority' LIMIT 1"
        );
        if (!rows.isEmpty()) {
          Map<String, Object> row = rows.get(0);
          String dataType = text(row.get("data_type")).toLowerCase(Locale.ROOT);
          String columnType = text(row.get("column_type")).toLowerCase(Locale.ROOT);
          if (dataType.contains("int")) {
            detected = PriorityStoreMode.NUMERIC;
          } else if (columnType.contains("'low'") || columnType.contains("'normal'")) {
            detected = PriorityStoreMode.EN;
          } else {
            detected = PriorityStoreMode.ZH;
          }
        }
      } catch (Exception ignore) {
        detected = PriorityStoreMode.ZH;
      }
      priorityStoreMode = detected;
      return detected;
    }
  }

  private String normalizePriorityToZh(String input) {
    String value = text(input).trim();
    if (value.isEmpty()) {
      return "普通";
    }
    String lower = value.toLowerCase(Locale.ROOT);
    return switch (lower) {
      case "low", "较低", "低", "1" -> "低";
      case "normal", "普通", "中", "2" -> "普通";
      case "high", "高", "3" -> "高";
      case "urgent", "紧急", "加急", "4" -> "紧急";
      default -> switch (value) {
        case "低", "普通", "高", "紧急" -> value;
        default -> "普通";
      };
    };
  }

  private String zhToEnPriority(String zh) {
    return switch (zh) {
      case "低" -> "low";
      case "高" -> "high";
      case "紧急" -> "urgent";
      default -> "normal";
    };
  }

  private String zhToNumericPriority(String zh) {
    return switch (zh) {
      case "低" -> "1";
      case "高" -> "3";
      case "紧急" -> "4";
      default -> "2";
    };
  }

  private String text(Object value) {
    return value == null ? "" : String.valueOf(value);
  }

  public int updateChatMeta(
    Integer gid,
    String chatJson,
    String state,
    String lastMessageAt,
    String lastMessageFrom,
    String lastSnippet,
    Integer unreadUser,
    Integer unreadAgent,
    String lastReadUserAt,
    String lastReadAgentAt,
    String updatedAt
  ) {
    String sql =
      "UPDATE qingka_wangke_gongdan SET chat=?,state=?,last_message_at=?,last_message_from=?,last_snippet=?," +
      "unread_user=?,unread_agent=?,last_read_user_at=?,last_read_agent_at=?,updated_at=?,version=version+1 WHERE gid=?";
    return jdbcTemplate.update(
      sql,
      chatJson,
      state,
      lastMessageAt,
      lastMessageFrom,
      lastSnippet,
      unreadUser,
      unreadAgent,
      lastReadUserAt,
      lastReadAgentAt,
      updatedAt,
      gid
    );
  }

  public int updateReadMeta(
    Integer gid,
    String chatJson,
    Integer unreadUser,
    Integer unreadAgent,
    String lastReadUserAt,
    String lastReadAgentAt,
    String updatedAt
  ) {
    String sql =
      "UPDATE qingka_wangke_gongdan SET chat=?,unread_user=?,unread_agent=?,last_read_user_at=?,last_read_agent_at=?," +
      "updated_at=?,version=version+1 WHERE gid=?";
    return jdbcTemplate.update(
      sql,
      chatJson,
      unreadUser,
      unreadAgent,
      lastReadUserAt,
      lastReadAgentAt,
      updatedAt,
      gid
    );
  }

  public int updateImageChatMeta(
    Integer gid,
    String imagesJson,
    String chatJson,
    String state,
    String lastMessageAt,
    String lastMessageFrom,
    String lastSnippet,
    Integer unreadUser,
    Integer unreadAgent,
    String lastReadUserAt,
    String lastReadAgentAt,
    String updatedAt
  ) {
    String sql =
      "UPDATE qingka_wangke_gongdan SET images=?,chat=?,state=?,last_message_at=?,last_message_from=?,last_snippet=?," +
      "unread_user=?,unread_agent=?,last_read_user_at=?,last_read_agent_at=?,updated_at=?,version=version+1 WHERE gid=?";
    return jdbcTemplate.update(
      sql,
      imagesJson,
      chatJson,
      state,
      lastMessageAt,
      lastMessageFrom,
      lastSnippet,
      unreadUser,
      unreadAgent,
      lastReadUserAt,
      lastReadAgentAt,
      updatedAt,
      gid
    );
  }

  public int updateState(Integer gid, String state, String closedAt, String closeReason, String updatedAt) {
    String sql =
      "UPDATE qingka_wangke_gongdan SET state=?,closed_at=?,close_reason=?,updated_at=?,version=version+1 WHERE gid=?";
    return jdbcTemplate.update(sql, state, closedAt, closeReason, updatedAt, gid);
  }

  public int removeById(Integer gid) {
    return jdbcTemplate.update("DELETE FROM qingka_wangke_gongdan WHERE gid = ? LIMIT 1", gid);
  }

  public int updateTags(Integer gid, String tags, String updatedAt) {
    String sql = "UPDATE qingka_wangke_gongdan SET tags=?,updated_at=?,version=version+1 WHERE gid=?";
    return jdbcTemplate.update(sql, tags, updatedAt, gid);
  }

  public int decreaseMoneyIfEnough(Integer uid, BigDecimal amount) {
    if (uid == null || uid <= 0 || amount == null || amount.signum() <= 0) {
      return 0;
    }
    String sql =
      "UPDATE qingka_wangke_user " +
      "SET money = CAST(IFNULL(money,0) AS DECIMAL(16,3)) - ? " +
      "WHERE uid=? AND CAST(IFNULL(money,0) AS DECIMAL(16,3)) >= ? LIMIT 1";
    return jdbcTemplate.update(sql, amount, uid, amount);
  }

  public String findConfigValue(String key) {
    if (key == null || key.isBlank()) {
      return null;
    }
    String sql =
      "SELECT COALESCE(" +
      "(SELECT `k` FROM qingka_wangke_config WHERE `v` = ? LIMIT 1)," +
      "(SELECT `v` FROM qingka_wangke_config WHERE `k` = ? LIMIT 1)" +
      ")";
    List<String> rows = jdbcTemplate.query(sql, (rs, rowNum) -> rs.getString(1), key, key);
    if (rows == null || rows.isEmpty()) {
      return null;
    }
    String out = rows.get(0);
    return out == null || out.isBlank() ? null : out.trim();
  }

  public List<Map<String, Object>> usersByIds(Collection<Integer> uids) {
    if (uids == null || uids.isEmpty()) {
      return new ArrayList<>();
    }
    StringBuilder sql = new StringBuilder("SELECT uid,`user`,name,qq FROM qingka_wangke_user WHERE uid IN (");
    List<Object> args = new ArrayList<>();
    int i = 0;
    for (Integer uid : uids) {
      if (uid == null || uid <= 0) {
        continue;
      }
      if (i > 0) {
        sql.append(',');
      }
      sql.append('?');
      args.add(uid);
      i++;
    }
    if (i <= 0) {
      return new ArrayList<>();
    }
    sql.append(')');
    return jdbcTemplate.queryForList(sql.toString(), args.toArray());
  }

  private SqlAndArgs buildListWhere(
    Integer currentUid,
    boolean admin,
    String keyword,
    String state,
    String region,
    Integer uid
  ) {
    StringBuilder where = new StringBuilder("WHERE 1=1");
    List<Object> args = new ArrayList<>();

    if (!admin) {
      where.append(" AND g.uid = ?");
      args.add(currentUid);
    } else if (uid != null && uid > 0) {
      where.append(" AND g.uid = ?");
      args.add(uid);
    }

    String safeKeyword = trim(keyword);
    if (safeKeyword != null) {
      where.append(" AND (g.title LIKE ? OR g.content LIKE ? OR g.region LIKE ? OR g.oid LIKE ? OR CAST(g.uid AS CHAR) LIKE ?)");
      String like = "%" + safeKeyword + "%";
      args.add(like);
      args.add(like);
      args.add(like);
      args.add(like);
      args.add(like);
    }

    String safeState = trim(state);
    if (safeState != null) {
      where.append(" AND g.state = ?");
      args.add(safeState);
    }

    String safeRegion = trim(region);
    if (safeRegion != null) {
      where.append(" AND g.region = ?");
      args.add(safeRegion);
    }
    return new SqlAndArgs(where.toString(), args);
  }

  private String trim(String value) {
    if (value == null) {
      return null;
    }
    String out = value.trim();
    return out.isEmpty() ? null : out;
  }

  private static class SqlAndArgs {
    private final String sql;
    private final List<Object> args;

    private SqlAndArgs(String sql, List<Object> args) {
      this.sql = sql;
      this.args = args;
    }
  }

  private enum PriorityStoreMode {
    ZH,
    EN,
    NUMERIC
  }
}
