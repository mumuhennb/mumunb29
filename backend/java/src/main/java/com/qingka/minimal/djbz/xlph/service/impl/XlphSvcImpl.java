package com.qingka.minimal.djbz.xlph.service.impl;

import com.qingka.common.exception.BizException;
import com.qingka.minimal.djbz.xlph.service.XlphSvc;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service("djbzXlphSvc")
public class XlphSvcImpl implements XlphSvc {
  private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

  private final JdbcTemplate jdbc;

  public XlphSvcImpl(JdbcTemplate jdbcTemplate) {
    this.jdbc = jdbcTemplate;
  }

  @Override
  public Map<String, Object> list(Integer uid, Map<String, Object> payload) {
    ensureAuthenticated(uid);

    String type = normalizeType(text(firstNonNull(payload.get("type"), mapGet(payload, "cx", "type"))));
    int page = Math.max(1, toInt(firstNonNull(payload.get("page"), mapGet(payload, "cx", "page")), 1));
    int pageSize = toInt(
      firstNonNull(payload.get("pagesize"), firstNonNull(payload.get("limit"), mapGet(payload, "cx", "pagesize"))),
      15
    );
    if (pageSize <= 0) {
      pageSize = 15;
    }
    pageSize = Math.min(pageSize, 100);

    String keyword = trim(
      text(
        firstNonNull(
          payload.get("keyword"),
          firstNonNull(payload.get("name"), firstNonNull(payload.get("q"), mapGet(payload, "cx", "keyword")))
        )
      )
    );

    List<Map<String, Object>> rankedRows = "daili".equals(type) ? buildAgentRankList() : buildClassRankList(type);
    List<Map<String, Object>> filtered = filterByKeyword(rankedRows, type, keyword);

    int total = filtered.size();
    int lastPage = Math.max(1, (int) Math.ceil(total * 1.0 / pageSize));
    int safePage = Math.min(page, lastPage);
    int fromIndex = Math.max(0, (safePage - 1) * pageSize);
    int toIndex = Math.min(fromIndex + pageSize, total);
    List<Map<String, Object>> pagedRows = fromIndex >= toIndex
      ? Collections.emptyList()
      : new ArrayList<>(filtered.subList(fromIndex, toIndex));

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("data", pagedRows);
    out.put("count", total);
    out.put("total", total);
    out.put("current_page", safePage);
    out.put("last_page", lastPage);
    out.put("pagesize", pageSize);
    out.put("type", type);
    return out;
  }

  private List<Map<String, Object>> buildAgentRankList() {
    String thirtyDaysAgo = LocalDate.now().minusDays(30).format(DATE_FORMAT);

    Set<Integer> mijiaUidSet = new HashSet<>();
    List<Map<String, Object>> mijiaRows = jdbc.queryForList("SELECT DISTINCT uid FROM qingka_wangke_mijia");
    for (Map<String, Object> mijiaRow : mijiaRows) {
      Integer mijiaUid = toNullableInt(mijiaRow.get("uid"));
      if (mijiaUid != null && mijiaUid > 0) {
        mijiaUidSet.add(mijiaUid);
      }
    }

    Map<Integer, Long> totalOrderMap = queryCountMap(
      "SELECT uid, COUNT(*) AS total_num FROM qingka_wangke_order GROUP BY uid",
      "uid",
      "total_num"
    );
    Map<Integer, Long> recentOrderMap = queryCountMap(
      "SELECT uid, COUNT(*) AS weekly_num FROM qingka_wangke_order WHERE addtime >= ? GROUP BY uid",
      "uid",
      "weekly_num",
      thirtyDaysAgo
    );

    List<Map<String, Object>> rows = jdbc.queryForList(
      "SELECT uid, `user`, zcz, money FROM qingka_wangke_user u WHERE " + notSuperUserSql("u.uid")
    );
    List<Map<String, Object>> rankedRows = new ArrayList<>();
    for (Map<String, Object> row : rows) {
      Integer agentUid = toNullableInt(row.get("uid"));
      if (agentUid == null || agentUid <= 0 || mijiaUidSet.contains(agentUid)) {
        continue;
      }

      Map<String, Object> item = new LinkedHashMap<>();
      item.put("uid", agentUid);
      item.put("name", maskUser(text(row.get("user"))));
      item.put("totalOrderNum", toLong(totalOrderMap.get(agentUid)));
      item.put("zcz", toDouble(row.get("zcz")));
      item.put("weeklyOrderNum", toLong(recentOrderMap.get(agentUid)));
      item.put("money", toDouble(row.get("money")));
      rankedRows.add(item);
    }

    assignRankByNumber(rankedRows, "totalOrderNum", "orderRank");
    assignRankByNumber(rankedRows, "zcz", "zczRank");
    assignRankByNumber(rankedRows, "weeklyOrderNum", "weeklyOrderRank");
    assignRankByNumber(rankedRows, "money", "moneyRank");

    for (Map<String, Object> row : rankedRows) {
      double totalRank = toDouble(row.get("orderRank")) * 0.3
        + toDouble(row.get("zczRank")) * 0.25
        + toDouble(row.get("weeklyOrderRank")) * 0.25
        + toDouble(row.get("moneyRank")) * 0.2;
      row.put("totalRank", totalRank);
    }

    rankedRows.sort(Comparator.comparingDouble(row -> toDouble(row.get("totalRank"))));

    List<Map<String, Object>> topRows = rankedRows.size() > 15
      ? new ArrayList<>(rankedRows.subList(0, 15))
      : new ArrayList<>(rankedRows);
    assignFinalRank(topRows);
    for (Map<String, Object> row : topRows) {
      row.remove("orderRank");
      row.remove("zczRank");
      row.remove("weeklyOrderRank");
      row.remove("moneyRank");
      row.remove("totalRank");
    }
    return topRows;
  }

  private List<Map<String, Object>> buildClassRankList(String type) {
    List<Map<String, Object>> classRows = jdbc.queryForList("SELECT cid, name FROM qingka_wangke_class");
    Map<Integer, Long> countMap = switch (type) {
      case "all" -> queryCountMap(
        "SELECT cid, COUNT(*) AS order_num FROM qingka_wangke_order GROUP BY cid",
        "cid",
        "order_num"
      );
      case "week" -> queryCountMap(
        "SELECT cid, COUNT(*) AS order_num FROM qingka_wangke_order WHERE YEARWEEK(addtime, 1) = YEARWEEK(NOW(), 1) GROUP BY cid",
        "cid",
        "order_num"
      );
      default -> queryCountMap(
        "SELECT cid, COUNT(*) AS order_num FROM qingka_wangke_order WHERE DATE(addtime) = ? GROUP BY cid",
        "cid",
        "order_num",
        LocalDate.now().format(DATE_FORMAT)
      );
    };

    List<Map<String, Object>> rows = new ArrayList<>();
    for (Map<String, Object> classRow : classRows) {
      Integer cid = toNullableInt(classRow.get("cid"));
      if (cid == null || cid <= 0) {
        continue;
      }
      Map<String, Object> item = new LinkedHashMap<>();
      item.put("cid", cid);
      item.put("name", nvl(trim(text(classRow.get("name"))), "-"));
      item.put("orderNum", (double) toLong(countMap.get(cid)));
      rows.add(item);
    }

    rows.sort(Comparator.comparingDouble((Map<String, Object> row) -> toDouble(row.get("orderNum"))).reversed());
    List<Map<String, Object>> topRows = rows.size() > 15 ? new ArrayList<>(rows.subList(0, 15)) : rows;
    assignFinalRank(topRows);
    return topRows;
  }

  private List<Map<String, Object>> filterByKeyword(List<Map<String, Object>> rows, String type, String keyword) {
    if (keyword == null) {
      return rows;
    }
    String normalizedKeyword = keyword.toLowerCase();
    List<Map<String, Object>> filtered = new ArrayList<>();
    for (Map<String, Object> row : rows) {
      String name = text(row.get("name")).toLowerCase();
      String idText = "daili".equals(type)
        ? String.valueOf(toNullableInt(row.get("uid")))
        : String.valueOf(toNullableInt(row.get("cid")));
      if (name.contains(normalizedKeyword) || idText.contains(normalizedKeyword)) {
        filtered.add(row);
      }
    }
    return filtered;
  }

  private void assignRankByNumber(List<Map<String, Object>> rows, String valueField, String rankField) {
    List<Map<String, Object>> sorted = new ArrayList<>(rows);
    sorted.sort(Comparator.comparingDouble((Map<String, Object> row) -> toDouble(row.get(valueField))).reversed());
    for (int i = 0; i < sorted.size(); i++) {
      sorted.get(i).put(rankField, i + 1);
    }
  }

  private void assignFinalRank(List<Map<String, Object>> rows) {
    for (int i = 0; i < rows.size(); i++) {
      rows.get(i).put("rank", i + 1);
    }
  }

  private Map<Integer, Long> queryCountMap(String sql, String idKey, String countKey, Object... args) {
    List<Map<String, Object>> rows = jdbc.queryForList(sql, args);
    Map<Integer, Long> map = new HashMap<>();
    for (Map<String, Object> row : rows) {
      Integer id = toNullableInt(row.get(idKey));
      if (id == null) {
        continue;
      }
      map.put(id, toLong(row.get(countKey)));
    }
    return map;
  }

  private void ensureAuthenticated(Integer uid) {
    if (uid == null || uid <= 0) {
      throw new BizException(401, "Unauthorized");
    }
  }

  private String notSuperUserSql(String uidExpr) {
    return "NOT EXISTS ("
      + "SELECT 1 FROM qingka_wangke_user_role ur "
      + "JOIN qingka_wangke_role r ON r.id = ur.role_id "
      + "WHERE ur.uid = " + uidExpr + " "
      + "AND r.status = 1 AND r.enabled = 1 "
      + "AND UPPER(TRIM(IFNULL(r.role_key, ''))) IN ('R_SUPER','SUPER')"
      + ")";
  }

  private Object firstNonNull(Object first, Object second) {
    return first == null ? second : first;
  }

  private Object firstNonNull(Object first, Object second, Object third) {
    return firstNonNull(firstNonNull(first, second), third);
  }

  @SuppressWarnings("unchecked")
  private Object mapGet(Map<String, Object> source, String key, String field) {
    if (source == null) {
      return null;
    }
    Object value = source.get(key);
    if (!(value instanceof Map<?, ?> map)) {
      return null;
    }
    return ((Map<String, Object>) map).get(field);
  }

  private String normalizeType(String rawType) {
    if ("daili".equalsIgnoreCase(rawType)) {
      return "daili";
    }
    if ("all".equalsIgnoreCase(rawType)) {
      return "all";
    }
    if ("week".equalsIgnoreCase(rawType)) {
      return "week";
    }
    return "today";
  }

  private String text(Object value) {
    return value == null ? "" : String.valueOf(value).trim();
  }

  private String trim(String value) {
    if (value == null) {
      return null;
    }
    String out = value.trim();
    return out.isEmpty() ? null : out;
  }

  private long toLong(Object value) {
    if (value == null) {
      return 0L;
    }
    if (value instanceof Number numberValue) {
      return numberValue.longValue();
    }
    try {
      return Long.parseLong(String.valueOf(value).trim());
    } catch (Exception ignored) {
      return 0L;
    }
  }

  private int toInt(Object value, int defaultValue) {
    if (value == null) {
      return defaultValue;
    }
    if (value instanceof Number numberValue) {
      return numberValue.intValue();
    }
    try {
      String text = String.valueOf(value).trim();
      if (text.isEmpty()) {
        return defaultValue;
      }
      return Integer.parseInt(text);
    } catch (Exception ignored) {
      return defaultValue;
    }
  }

  private Integer toNullableInt(Object value) {
    if (value == null) {
      return null;
    }
    if (value instanceof Number numberValue) {
      return numberValue.intValue();
    }
    try {
      String text = String.valueOf(value).trim();
      if (text.isEmpty()) {
        return null;
      }
      return Integer.parseInt(text);
    } catch (Exception ignored) {
      return null;
    }
  }

  private double toDouble(Object value) {
    if (value == null) {
      return 0D;
    }
    if (value instanceof Number numberValue) {
      return numberValue.doubleValue();
    }
    try {
      String text = String.valueOf(value).trim();
      if (text.isEmpty()) {
        return 0D;
      }
      return Double.parseDouble(text);
    } catch (Exception ignored) {
      return 0D;
    }
  }

  private String maskUser(String user) {
    String username = trim(user);
    if (username == null) {
      return "--";
    }
    int keepLength = Math.min(4, username.length());
    int stars = Math.max(0, username.length() - keepLength);
    return username.substring(0, keepLength) + "*".repeat(stars);
  }

  private String nvl(String value, String defaultValue) {
    return value == null ? defaultValue : value;
  }
}
