package com.qingka.minimal.xtgl.sppz.wkkg.service.impl;

import com.qingka.minimal.security.AdminRoleSupport;
import com.qingka.minimal.xtgl.sppz.wkkg.exception.WkkgBizEx;
import com.qingka.minimal.xtgl.sppz.wkkg.service.WkkgSvc;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("xtglSppzWkkgSvc")
public class WkkgSvcImpl implements WkkgSvc {
  private static final String TABLE_CLASS = "qingka_wangke_class";

  private static final List<String> SWITCH_FIELDS = List.of(
    "gaimi",
    "zanting",
    "rizhi",
    "fankui",
    "youxian",
    "qiehuanxiangmu",
    "zdyfskg",
    "zdysckg",
    "kjxxkg",
    "shoudongjiaojuankg",
    "anquanmoshikg",
    "zhsrzkg",
    "kechengzhuanhuankg",
    "shichangxiugaikg",
    "zhouqixiugaikg",
    "yjyxuexijilukg"
  );

  private static final Set<String> ALLOW_UPDATE_FIELDS = new LinkedHashSet<>();

  static {
    ALLOW_UPDATE_FIELDS.add("status");
    ALLOW_UPDATE_FIELDS.addAll(SWITCH_FIELDS);
  }

  private final JdbcTemplate jdbc;
  private final AdminRoleSupport adminRoleSupport;
  private final Map<String, Boolean> classColumnExists = new ConcurrentHashMap<>();

  public WkkgSvcImpl(JdbcTemplate jdbcTemplate, AdminRoleSupport adminRoleSupport) {
    this.jdbc = jdbcTemplate;
    this.adminRoleSupport = adminRoleSupport;
    ensureClassSwitchColumns();
  }

  @Override
  public Map<String, Object> list(
    Integer currentUid,
    int page,
    int size,
    String keyword,
    Integer fenlei,
    Integer docking,
    Integer status
  ) {
    ensureAdmin(currentUid);

    int pageNum = Math.max(page, 1);
    int pageSize = Math.min(Math.max(size, 1), 500);
    int offset = (pageNum - 1) * pageSize;

    String key = trimToNull(keyword);
    Integer safeFenlei = toPositiveInt(fenlei);
    Integer safeDocking = toPositiveInt(docking);
    Integer safeStatus = normalizeNullableFlag(status);

    List<String> where = new ArrayList<>();
    List<Object> args = new ArrayList<>();

    if (key != null) {
      where.add("(CAST(c.cid AS CHAR) LIKE ? OR c.name LIKE ?)");
      args.add("%" + key + "%");
      args.add("%" + key + "%");
    }
    if (safeFenlei != null) {
      where.add("c.fenlei = ?");
      args.add(String.valueOf(safeFenlei));
    }
    if (safeDocking != null) {
      where.add("c.docking = ?");
      args.add(String.valueOf(safeDocking));
    }
    if (safeStatus != null) {
      where.add("c.status = ?");
      args.add(safeStatus);
    }

    String whereSql = where.isEmpty() ? "" : (" WHERE " + String.join(" AND ", where));

    Long totalObj = jdbc.queryForObject(
      "SELECT COUNT(*) FROM " + TABLE_CLASS + " c" + whereSql,
      Long.class,
      args.toArray()
    );
    long total = totalObj == null ? 0L : totalObj;

    List<Map<String, Object>> list = new ArrayList<>();
    if (total > 0) {
      List<Object> queryArgs = new ArrayList<>(args);
      queryArgs.add(offset);
      queryArgs.add(pageSize);
      String switchSelectSql = buildSwitchSelectSql();

      String sql =
        "SELECT c.cid,c.name,c.status,c.fenlei,c.docking"
          + switchSelectSql
          + ","
          + "COALESCE(f.name,'') AS fenlei_name, COALESCE(h.name,'') AS docking_name "
          + "FROM "
          + TABLE_CLASS
          + " c "
          + "LEFT JOIN qingka_wangke_fenlei f ON CAST(c.fenlei AS UNSIGNED)=f.id "
          + "LEFT JOIN qingka_wangke_huoyuan h ON CAST(c.docking AS UNSIGNED)=h.hid"
          + whereSql
          + " ORDER BY c.cid ASC LIMIT ?, ?";

      list = jdbc.queryForList(sql, queryArgs.toArray());
    }

    Map<String, Object> stats = new LinkedHashMap<>();
    stats.put("total", total);
    Long enabledObj = jdbc.queryForObject(
      "SELECT COUNT(*) FROM " + TABLE_CLASS + " WHERE status = 1",
      Long.class
    );
    stats.put("enabled", enabledObj == null ? 0L : enabledObj);

    Map<String, Object> ret = new LinkedHashMap<>();
    ret.put("list", list);
    ret.put("total", total);
    ret.put("page", pageNum);
    ret.put("size", pageSize);
    ret.put("stats", stats);
    return ret;
  }

  @Override
  public List<Map<String, Object>> fenleiOptions(Integer currentUid) {
    ensureAdmin(currentUid);
    return jdbc.queryForList(
      "SELECT id,name FROM qingka_wangke_fenlei WHERE status <> 0 ORDER BY id ASC"
    );
  }

  @Override
  public List<Map<String, Object>> huoyuanOptions(Integer currentUid) {
    ensureAdmin(currentUid);
    return jdbc.queryForList("SELECT hid,name FROM qingka_wangke_huoyuan ORDER BY hid ASC");
  }

  @Override
  @Transactional
  public void updateOne(Integer currentUid, Integer cid, Map<String, Object> updates) {
    ensureAdmin(currentUid);
    Integer safeCid = toPositiveInt(cid);
    if (safeCid == null) {
      throw new WkkgBizEx(400, "cid is required");
    }

    Map<String, Object> safeUpdates = normalizeUpdates(updates);
    if (safeUpdates.isEmpty()) {
      throw new WkkgBizEx(400, "updates is empty");
    }

    List<String> sets = new ArrayList<>();
    List<Object> args = new ArrayList<>();
    for (Map.Entry<String, Object> entry : safeUpdates.entrySet()) {
      sets.add(entry.getKey() + " = ?");
      args.add(entry.getValue());
    }
    args.add(safeCid);

    jdbc.update(
      "UPDATE " + TABLE_CLASS + " SET " + String.join(", ", sets) + " WHERE cid = ? LIMIT 1",
      args.toArray()
    );
  }

  @Override
  @Transactional
  public void batchUpdate(Integer currentUid, List<Integer> cids, Map<String, Object> updates) {
    ensureAdmin(currentUid);

    List<Integer> safeCids = normalizeIds(cids);
    if (safeCids.isEmpty()) {
      throw new WkkgBizEx(400, "cids is required");
    }

    Map<String, Object> safeUpdates = normalizeUpdates(updates);
    if (safeUpdates.isEmpty()) {
      throw new WkkgBizEx(400, "updates is empty");
    }

    List<String> sets = new ArrayList<>();
    List<Object> args = new ArrayList<>();
    for (Map.Entry<String, Object> entry : safeUpdates.entrySet()) {
      sets.add(entry.getKey() + " = ?");
      args.add(entry.getValue());
    }

    args.addAll(safeCids);

    jdbc.update(
      "UPDATE "
        + TABLE_CLASS
        + " SET "
        + String.join(", ", sets)
        + " WHERE cid IN ("
        + repeatQuestionMarks(safeCids.size())
        + ")",
      args.toArray()
    );
  }

  private Map<String, Object> normalizeUpdates(Map<String, Object> updates) {
    Map<String, Object> source = updates == null ? Collections.emptyMap() : updates;
    Map<String, Object> out = new LinkedHashMap<>();

    for (String field : ALLOW_UPDATE_FIELDS) {
      if (!source.containsKey(field)) {
        continue;
      }
      if (!"status".equals(field) && !hasClassColumn(field)) {
        continue;
      }
      Integer flag = normalizeFlag(toInt(source.get(field)), 0);
      out.put(field, flag);
    }

    return out;
  }

  private String repeatQuestionMarks(int count) {
    if (count <= 0) {
      return "";
    }
    return String.join(",", Collections.nCopies(count, "?"));
  }

  private List<Integer> normalizeIds(List<Integer> ids) {
    if (ids == null || ids.isEmpty()) {
      return Collections.emptyList();
    }
    Set<Integer> set = new LinkedHashSet<>();
    for (Integer id : ids) {
      Integer safe = toPositiveInt(id);
      if (safe != null) {
        set.add(safe);
      }
    }
    return new ArrayList<>(set);
  }

  private Integer normalizeNullableFlag(Integer value) {
    if (value == null) {
      return null;
    }
    return normalizeFlag(value, 0);
  }

  private int normalizeFlag(Integer value, int fallback) {
    if (value == null) {
      return fallback;
    }
    return value == 1 ? 1 : 0;
  }

  private Integer toPositiveInt(Object value) {
    Integer n = toInt(value);
    if (n == null || n <= 0) {
      return null;
    }
    return n;
  }

  private Integer toInt(Object value) {
    if (value == null) {
      return null;
    }
    if (value instanceof Number number) {
      return number.intValue();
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

  private String trimToNull(String value) {
    if (value == null) {
      return null;
    }
    String out = value.trim();
    return out.isEmpty() ? null : out;
  }

  private String buildSwitchSelectSql() {
    StringBuilder sb = new StringBuilder();
    for (String field : SWITCH_FIELDS) {
      if (hasClassColumn(field)) {
        sb.append(", COALESCE(c.").append(field).append(",0) AS ").append(field);
      } else {
        sb.append(", 0 AS ").append(field);
      }
    }
    return sb.toString();
  }

  private boolean hasClassColumn(String column) {
    return classColumnExists.computeIfAbsent(column, key -> {
      try {
        Integer count = jdbc.queryForObject(
          "SELECT COUNT(*) FROM information_schema.columns "
            + "WHERE table_schema=DATABASE() AND table_name='qingka_wangke_class' AND column_name=?",
          Integer.class,
          key
        );
        return count != null && count > 0;
      } catch (Exception ignored) {
        return false;
      }
    });
  }

  private void ensureClassSwitchColumns() {
    ensureClassSwitchColumn(
      "kechengzhuanhuankg",
      "tinyint(1) NOT NULL DEFAULT 0 COMMENT '课程转换显示：0关1开'"
    );
    ensureClassSwitchColumn(
      "shichangxiugaikg",
      "tinyint(1) NOT NULL DEFAULT 0 COMMENT '改时长显示：0关1开'"
    );
    ensureClassSwitchColumn(
      "zhouqixiugaikg",
      "tinyint(1) NOT NULL DEFAULT 0 COMMENT '改周期显示：0关1开'"
    );
    ensureClassSwitchColumn(
      "yjyxuexijilukg",
      "tinyint(1) NOT NULL DEFAULT 0 COMMENT '易教育学习记录显示：0关1开'"
    );
  }

  private void ensureClassSwitchColumn(String column, String ddlType) {
    try {
      if (hasClassColumn(column)) {
        return;
      }
      jdbc.execute(
        "ALTER TABLE `qingka_wangke_class` ADD COLUMN `"
          + column
          + "` "
          + ddlType
          + " AFTER `zhsrzkg`"
      );
      classColumnExists.put(column, true);
    } catch (Exception ignored) {
      // Keep compatibility with limited DB users.
    }
  }

  private void ensureAdmin(Integer currentUid) {
    if (currentUid == null || currentUid <= 0) {
      throw new WkkgBizEx(401, "Unauthorized");
    }
    if (!adminRoleSupport.isAdminOrSuper(currentUid)) {
      throw new WkkgBizEx(403, "No permission");
    }
  }
}

