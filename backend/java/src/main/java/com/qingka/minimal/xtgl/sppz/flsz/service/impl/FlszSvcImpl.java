package com.qingka.minimal.xtgl.sppz.flsz.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.qingka.minimal.common.PageData;
import com.qingka.minimal.security.AdminRoleSupport;
import com.qingka.minimal.xtgl.sppz.flsz.exception.FlszBizEx;
import com.qingka.minimal.xtgl.sppz.flsz.dto.FlszListItem;
import com.qingka.minimal.xtgl.sppz.flsz.dto.FlszSaveRequest;
import com.qingka.minimal.xtgl.sppz.flsz.dto.FlszSortRequest;
import com.qingka.minimal.xtgl.sppz.flsz.service.FlszSvc;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FlszSvcImpl implements FlszSvc {
  private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern(
    "yyyy-MM-dd HH:mm:ss"
  );
  private static final TypeReference<List<String>> STRING_LIST_TYPE = new TypeReference<>() {};

  private final JdbcTemplate jdbc;
  private final ObjectMapper objectMapper;
  private final AdminRoleSupport adminRoleSupport;

  public FlszSvcImpl(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper, AdminRoleSupport adminRoleSupport) {
    this.jdbc = jdbcTemplate;
    this.objectMapper = objectMapper;
    this.adminRoleSupport = adminRoleSupport;
  }

  @Override
  public PageData<FlszListItem> list(
    Integer currentUid,
    int page,
    int size,
    String keyword,
    String display,
    String recommend
  ) {
    ensureAdmin(currentUid);

    int pageNum = Math.max(page, 1);
    int pageSize = Math.min(Math.max(size, 1), 200);
    int offset = (pageNum - 1) * pageSize;

    FenleiColumns columns = detectColumns();

    QueryFilter filter = buildListFilter(keyword, display, recommend);

    Long totalObject = jdbc.queryForObject(
      "SELECT COUNT(*) FROM qingka_wangke_fenlei f " + filter.sql,
      Long.class,
      filter.args.toArray()
    );
    long total = totalObject == null ? 0L : totalObject;

    String topSortColumn = columns.hasTopSort ? "f.top_sort" : "0 AS top_sort";
    String tagsJsonColumn = columns.hasTagsJson ? "f.tags_json" : "'' AS tags_json";

    String sql =
      "SELECT f.id, f.sort, f.name, f.status, f.tjxm, f.`time`, "
        + topSortColumn
        + ", "
        + tagsJsonColumn
        + ", COALESCE(c.cnt, 0) AS goods_count "
        + "FROM qingka_wangke_fenlei f "
        + "LEFT JOIN ("
        + "  SELECT CAST(fenlei AS UNSIGNED) AS fid, COUNT(*) AS cnt"
        + "  FROM qingka_wangke_class"
        + "  GROUP BY CAST(fenlei AS UNSIGNED)"
        + ") c ON c.fid = f.id "
        + filter.sql
        + " ORDER BY f.id ASC LIMIT ?, ?";

    List<Object> args = new ArrayList<>(filter.args);
    args.add(offset);
    args.add(pageSize);

    List<Map<String, Object>> rows = jdbc.queryForList(sql, args.toArray());
    List<FlszListItem> list = new ArrayList<>();
    for (Map<String, Object> row : rows) {
      list.add(toListItem(row));
    }

    return PageData.of(list, total, pageNum, pageSize);
  }

  @Override
  @Transactional
  public Integer create(Integer currentUid, FlszSaveRequest request) {
    ensureAdmin(currentUid);
    if (request == null) {
      throw new FlszBizEx(400, "request body is required");
    }

    String name = trimToNull(request.getName());
    if (name == null) {
      throw new FlszBizEx(400, "name is required");
    }

    FenleiColumns columns = detectColumns();

    int sort = normalizeInt(request.getSort(), 0);
    String status = normalizeStatus(request.getStatus(), "1");
    int tjxm = normalizeFlag(request.getTjxm(), 0);
    int topSort = tjxm == 1 ? normalizeInt(request.getTopSort(), 0) : 0;
    String tagsJson = toTagsText(request.getTags());

    List<String> columnsList = new ArrayList<>();
    List<Object> values = new ArrayList<>();

    columnsList.add("sort");
    values.add(sort);
    columnsList.add("name");
    values.add(name);
    columnsList.add("status");
    values.add(status);
    columnsList.add("tjxm");
    values.add(tjxm);
    columnsList.add("`time`");
    values.add(today());

    if (columns.hasTopSort) {
      columnsList.add("top_sort");
      values.add(topSort);
    }
    if (columns.hasTagsJson) {
      columnsList.add("tags_json");
      values.add(tagsJson);
    }

    String placeholders = columnsList
      .stream()
      .map(col -> "?")
      .collect(Collectors.joining(","));

    String sql =
      "INSERT INTO qingka_wangke_fenlei ("
        + String.join(",", columnsList)
        + ") VALUES ("
        + placeholders
        + ")";

    KeyHolder keyHolder = new GeneratedKeyHolder();
    jdbc.update(
      connection -> {
        var ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
        for (int i = 0; i < values.size(); i++) {
          ps.setObject(i + 1, values.get(i));
        }
        return ps;
      },
      keyHolder
    );

    Number key = keyHolder.getKey();
    return key == null ? 0 : key.intValue();
  }

  @Override
  @Transactional
  public void update(Integer currentUid, Integer id, FlszSaveRequest request) {
    ensureAdmin(currentUid);
    if (id == null || id <= 0) {
      throw new FlszBizEx(400, "invalid id");
    }
    if (request == null) {
      throw new FlszBizEx(400, "request body is required");
    }

    FenleiColumns columns = detectColumns();
    Map<String, Object> existing = selectById(id, columns);
    if (existing == null) {
      throw new FlszBizEx(404, "fenlei not found");
    }

    int sort = request.getSort() == null
      ? normalizeInt(existing.get("sort"), 0)
      : normalizeInt(request.getSort(), 0);

    String name = request.getName() == null
      ? trimToNull(text(existing.get("name")))
      : trimToNull(request.getName());
    if (name == null) {
      throw new FlszBizEx(400, "name is required");
    }

    String status = request.getStatus() == null
      ? normalizeStatus(text(existing.get("status")), "1")
      : normalizeStatus(request.getStatus(), "1");

    int oldTjxm = normalizeFlag(existing.get("tjxm"), 0);
    int tjxm = request.getTjxm() == null ? oldTjxm : normalizeFlag(request.getTjxm(), oldTjxm);

    int topSort = columns.hasTopSort
      ? (request.getTopSort() == null
        ? normalizeInt(existing.get("top_sort"), 0)
        : normalizeInt(request.getTopSort(), 0))
      : 0;

    List<String> tags = request.getTags() == null
      ? parseTags(text(existing.get("tags_json")))
      : request.getTags();

    if (tjxm != 1) {
      topSort = 0;
    }

    List<String> sets = new ArrayList<>();
    List<Object> values = new ArrayList<>();

    sets.add("sort = ?");
    values.add(sort);
    sets.add("name = ?");
    values.add(name);
    sets.add("status = ?");
    values.add(status);
    sets.add("tjxm = ?");
    values.add(tjxm);

    if (columns.hasTopSort) {
      sets.add("top_sort = ?");
      values.add(topSort);
    }
    if (columns.hasTagsJson) {
      sets.add("tags_json = ?");
      values.add(toTagsText(tags));
    }

    values.add(id);

    String sql =
      "UPDATE qingka_wangke_fenlei SET " + String.join(", ", sets) + " WHERE id = ? LIMIT 1";
    jdbc.update(sql, values.toArray());
  }

  @Override
  @Transactional
  public void deleteOne(Integer currentUid, Integer id) {
    ensureAdmin(currentUid);
    if (id == null || id <= 0) {
      throw new FlszBizEx(400, "invalid id");
    }
    jdbc.update("DELETE FROM qingka_wangke_fenlei WHERE id = ? LIMIT 1", id);
  }

  @Override
  @Transactional
  public void deleteBatch(Integer currentUid, List<Integer> ids) {
    ensureAdmin(currentUid);
    List<Integer> safeIds = normalizeIds(ids);
    if (safeIds.isEmpty()) {
      throw new FlszBizEx(400, "ids is required");
    }
    String placeholders = buildPlaceholders(safeIds.size());
    String sql = "DELETE FROM qingka_wangke_fenlei WHERE id IN (" + placeholders + ")";
    jdbc.update(sql, safeIds.toArray());
  }

  @Override
  @Transactional
  public void bulk(Integer currentUid, String op, List<Integer> ids) {
    ensureAdmin(currentUid);
    String action = trimToNull(op);
    if (action == null) {
      throw new FlszBizEx(400, "op is required");
    }

    List<Integer> safeIds = normalizeIds(ids);
    if (safeIds.isEmpty()) {
      throw new FlszBizEx(400, "ids is required");
    }

    FenleiColumns columns = detectColumns();
    String placeholders = buildPlaceholders(safeIds.size());

    String sql;
    String safeOp = action.toLowerCase(Locale.ROOT);
    if ("recommend".equals(safeOp)) {
      sql = "UPDATE qingka_wangke_fenlei SET tjxm = 1";
      if (columns.hasTopSort) {
        sql += ", top_sort = COALESCE(top_sort, 0)";
      }
      sql += " WHERE id IN (" + placeholders + ")";
    } else if ("unrecommend".equals(safeOp)) {
      sql = "UPDATE qingka_wangke_fenlei SET tjxm = 0";
      if (columns.hasTopSort) {
        sql += ", top_sort = 0";
      }
      sql += " WHERE id IN (" + placeholders + ")";
    } else if ("hide".equals(safeOp)) {
      sql = "UPDATE qingka_wangke_fenlei SET status = '0' WHERE id IN (" + placeholders + ")";
    } else if ("show".equals(safeOp)) {
      sql = "UPDATE qingka_wangke_fenlei SET status = '1' WHERE id IN (" + placeholders + ")";
    } else if ("delete".equals(safeOp)) {
      sql = "DELETE FROM qingka_wangke_fenlei WHERE id IN (" + placeholders + ")";
    } else {
      throw new FlszBizEx(400, "unknown op");
    }

    jdbc.update(sql, safeIds.toArray());
  }

  @Override
  @Transactional
  public int saveSort(Integer currentUid, List<FlszSortRequest.SortItem> list) {
    ensureAdmin(currentUid);
    if (list == null || list.isEmpty()) {
      throw new FlszBizEx(400, "list is required");
    }

    FenleiColumns columns = detectColumns();
    int updated = 0;
    for (FlszSortRequest.SortItem item : list) {
      if (item == null || item.getId() == null || item.getId() <= 0) {
        continue;
      }
      int sort = normalizeInt(item.getSort(), 0);
      if (columns.hasTopSort) {
        int topSort = normalizeInt(item.getTopSort(), 0);
        int count = jdbc.update(
          "UPDATE qingka_wangke_fenlei SET sort = ?, top_sort = ? WHERE id = ? LIMIT 1",
          sort,
          topSort,
          item.getId()
        );
        if (count > 0) {
          updated++;
        }
      } else {
        int count = jdbc.update(
          "UPDATE qingka_wangke_fenlei SET sort = ? WHERE id = ? LIMIT 1",
          sort,
          item.getId()
        );
        if (count > 0) {
          updated++;
        }
      }
    }
    return updated;
  }

  @Override
  @Transactional
  public List<Integer> hotRecommend(Integer currentUid, int topn) {
    ensureAdmin(currentUid);
    int safeTopn = Math.min(Math.max(topn, 1), 50);

    String since = LocalDateTime.now().minusDays(7).format(DATE_TIME_FORMATTER);
    List<Map<String, Object>> rows = jdbc.queryForList(
      "SELECT fenlei, COUNT(*) AS cnt FROM qingka_wangke_order "
        + "WHERE "
        + sqlToDateExpr("addtime")
        + " >= ? "
        + "GROUP BY fenlei ORDER BY cnt DESC LIMIT ?",
      since,
      safeTopn
    );

    List<Integer> selected = new ArrayList<>();
    for (Map<String, Object> row : rows) {
      Integer id = toInteger(row.get("fenlei"));
      if (id != null && id > 0) {
        selected.add(id);
      }
    }

    if (!selected.isEmpty()) {
      List<Integer> existing = jdbc.queryForList(
        "SELECT id FROM qingka_wangke_fenlei WHERE id IN (" + buildPlaceholders(selected.size()) + ")",
        Integer.class,
        selected.toArray()
      );
      Set<Integer> existingSet = new HashSet<>(existing);
      selected = selected.stream().filter(existingSet::contains).collect(Collectors.toList());
    }

    FenleiColumns columns = detectColumns();
    String resetSql = columns.hasTopSort
      ? "UPDATE qingka_wangke_fenlei SET tjxm = 0, top_sort = 0"
      : "UPDATE qingka_wangke_fenlei SET tjxm = 0";
    jdbc.update(resetSql);

    if (selected.isEmpty()) {
      return selected;
    }

    for (int i = 0; i < selected.size(); i++) {
      Integer id = selected.get(i);
      if (columns.hasTopSort) {
        jdbc.update("UPDATE qingka_wangke_fenlei SET tjxm = 1, top_sort = ? WHERE id = ?", i + 1, id);
      } else {
        jdbc.update("UPDATE qingka_wangke_fenlei SET tjxm = 1 WHERE id = ?", id);
      }
    }

    return selected;
  }

  private FlszListItem toListItem(Map<String, Object> row) {
    FlszListItem item = new FlszListItem();
    item.setId(toInteger(row.get("id")));
    item.setSort(normalizeInt(row.get("sort"), 0));
    item.setTopSort(normalizeInt(row.get("top_sort"), 0));
    item.setName(defaultString(text(row.get("name"))));
    item.setStatus(defaultString(text(row.get("status"))));
    item.setTjxm(normalizeFlag(row.get("tjxm"), 0));
    item.setTime(defaultString(text(row.get("time"))));
    item.setTagsJson(defaultString(text(row.get("tags_json"))));
    item.setGoodsCount(normalizeInt(row.get("goods_count"), 0));
    return item;
  }

  private Map<String, Object> selectById(Integer id, FenleiColumns columns) {
    String sql =
      "SELECT id, sort, name, status, tjxm"
        + (columns.hasTopSort ? ", top_sort" : "")
        + (columns.hasTagsJson ? ", tags_json" : "")
        + " FROM qingka_wangke_fenlei WHERE id = ? LIMIT 1";

    List<Map<String, Object>> rows = jdbc.queryForList(sql, id);
    return rows.isEmpty() ? null : rows.get(0);
  }

  private QueryFilter buildListFilter(String keyword, String display, String recommend) {
    StringBuilder where = new StringBuilder("WHERE 1 = 1");
    List<Object> args = new ArrayList<>();

    String safeKeyword = trimToNull(keyword);
    if (safeKeyword != null) {
      String like = "%" + safeKeyword + "%";
      where.append(" AND (CAST(f.id AS CHAR) LIKE ? OR f.name LIKE ? OR f.status LIKE ?)");
      args.add(like);
      args.add(like);
      args.add(like);
    }

    String safeDisplay = normalizeDisplay(display);
    if ("visible".equals(safeDisplay)) {
      where.append(" AND IFNULL(f.status, '') <> '0'");
    } else if ("hidden".equals(safeDisplay)) {
      where.append(" AND IFNULL(f.status, '') = '0'");
    }

    String safeRecommend = trimToNull(recommend);
    if ("0".equals(safeRecommend) || "1".equals(safeRecommend)) {
      where.append(" AND IFNULL(f.tjxm, 0) = ?");
      args.add(Integer.parseInt(safeRecommend));
    }

    return new QueryFilter(where.toString(), args);
  }

  private String normalizeDisplay(String value) {
    String text = trimToNull(value);
    if (text == null) {
      return null;
    }
    if ("1".equals(text) || "show".equalsIgnoreCase(text) || "visible".equalsIgnoreCase(text)) {
      return "visible";
    }
    if ("0".equals(text) || "hide".equalsIgnoreCase(text) || "hidden".equalsIgnoreCase(text)) {
      return "hidden";
    }
    return null;
  }

  private FenleiColumns detectColumns() {
    return new FenleiColumns(hasColumn("top_sort"), hasColumn("tags_json"));
  }

  private boolean hasColumn(String column) {
    try {
      Integer count = jdbc.queryForObject(
        "SELECT COUNT(*) FROM information_schema.COLUMNS "
          + "WHERE TABLE_SCHEMA = DATABASE() "
          + "AND TABLE_NAME = 'qingka_wangke_fenlei' "
          + "AND COLUMN_NAME = ?",
        Integer.class,
        column
      );
      return count != null && count > 0;
    } catch (Exception ex) {
      return false;
    }
  }

  private String sqlToDateExpr(String column) {
    return "COALESCE("
      + "STR_TO_DATE(" + column + ", '%Y-%m-%d %H:%i:%s'),"
      + "STR_TO_DATE(" + column + ", '%Y-%m-%d'),"
      + "STR_TO_DATE(" + column + ", '%Y/%m/%d %H:%i:%s'),"
      + "STR_TO_DATE(" + column + ", '%Y/%m/%d')"
      + ")";
  }

  private String toTagsText(List<String> tags) {
    if (tags == null || tags.isEmpty()) {
      return "";
    }
    for (String item : tags) {
      String value = sanitizeTag(item);
      if (value != null) {
        return value;
      }
    }
    return "";
  }
  private List<String> parseTags(String raw) {
    String tag = extractSingleTag(raw);
    if (tag == null) {
      return new ArrayList<>();
    }
    List<String> out = new ArrayList<>();
    out.add(tag);
    return out;
  }

  private String extractSingleTag(String raw) {
    String text = trimToNull(raw);
    if (text == null) {
      return null;
    }

    try {
      List<String> parsed = objectMapper.readValue(text, STRING_LIST_TYPE);
      for (String item : parsed) {
        String tag = sanitizeTag(item);
        if (tag != null) {
          return tag;
        }
      }
    } catch (Exception ignored) {
      // ignore
    }

    try {
      String parsedText = objectMapper.readValue(text, String.class);
      String tag = sanitizeTag(parsedText);
      if (tag != null) {
        return tag;
      }
    } catch (Exception ignored) {
      // ignore
    }

    return sanitizeTag(text);
  }

  private String sanitizeTag(String raw) {
    String text = trimToNull(raw);
    if (text == null) {
      return null;
    }

    String value = text;
    while (value.startsWith("[") && value.endsWith("]") && value.length() >= 2) {
      value = value.substring(1, value.length() - 1).trim();
    }
    while (
      ((value.startsWith("\"") && value.endsWith("\"")) ||
        (value.startsWith("'") && value.endsWith("'"))) &&
      value.length() >= 2
    ) {
      value = value.substring(1, value.length() - 1).trim();
    }

    String[] parts = value.split("[,，;；\\r\\n\\t]+");
    value = parts.length == 0 ? value : parts[0].trim();
    value = value.replaceAll("^[\\[\\]\"'`]+|[\\[\\]\"'`]+$", "").trim();

    if (
      value.isEmpty() ||
      "[]".equals(value) ||
      "\"\"".equals(value) ||
      "null".equalsIgnoreCase(value)
    ) {
      return null;
    }
    return value;
  }

  private List<Integer> normalizeIds(List<Integer> ids) {
    if (ids == null || ids.isEmpty()) {
      return new ArrayList<>();
    }
    Set<Integer> dedup = new LinkedHashSet<>();
    for (Integer id : ids) {
      if (id != null && id > 0) {
        dedup.add(id);
      }
    }
    return new ArrayList<>(dedup);
  }

  private String buildPlaceholders(int count) {
    return String.join(",", Collections.nCopies(Math.max(count, 0), "?"));
  }

  private Integer toInteger(Object value) {
    if (value == null) {
      return null;
    }
    if (value instanceof Number n) {
      return n.intValue();
    }
    String text = trimToNull(String.valueOf(value));
    if (text == null) {
      return null;
    }
    try {
      return Integer.parseInt(text);
    } catch (NumberFormatException ex) {
      return null;
    }
  }

  private int normalizeInt(Object value, int fallback) {
    Integer number = toInteger(value);
    return number == null ? fallback : number;
  }

  private int normalizeFlag(Object value, int fallback) {
    Integer number = toInteger(value);
    if (number == null) {
      return fallback;
    }
    return number == 0 ? 0 : 1;
  }

  private String normalizeStatus(String value, String fallback) {
    String text = trimToNull(value);
    if (text == null) {
      return fallback;
    }
    return text;
  }

  private String text(Object value) {
    if (value == null) {
      return "";
    }
    return String.valueOf(value);
  }

  private String trimToNull(String value) {
    if (value == null) {
      return null;
    }
    String trimmed = value.trim();
    return trimmed.isEmpty() ? null : trimmed;
  }

  private String now() {
    return LocalDateTime.now().format(DATE_TIME_FORMATTER);
  }

  private String today() {
    return LocalDate.now().toString();
  }

  private String defaultString(String value) {
    return value == null ? "" : value;
  }

  private void ensureAuthenticated(Integer currentUid) {
    if (currentUid == null || currentUid <= 0) {
      throw new FlszBizEx(401, "Unauthorized");
    }
  }

  private void ensureAdmin(Integer currentUid) {
    ensureAuthenticated(currentUid);
    if (!adminRoleSupport.isAdminOrSuper(currentUid)) {
      throw new FlszBizEx(403, "No permission");
    }
  }

  private static class QueryFilter {
    private final String sql;
    private final List<Object> args;

    private QueryFilter(String sql, List<Object> args) {
      this.sql = sql;
      this.args = args;
    }
  }

  private static class FenleiColumns {
    private final boolean hasTopSort;
    private final boolean hasTagsJson;

    private FenleiColumns(boolean hasTopSort, boolean hasTagsJson) {
      this.hasTopSort = hasTopSort;
      this.hasTagsJson = hasTagsJson;
    }
  }
}


