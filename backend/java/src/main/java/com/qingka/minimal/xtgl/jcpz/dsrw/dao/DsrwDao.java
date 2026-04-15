package com.qingka.minimal.xtgl.jcpz.dsrw.dao;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository("xtglJcpzDsrwDao")
public class DsrwDao {
  private static final Logger log = LoggerFactory.getLogger(DsrwDao.class);
  private final JdbcTemplate jdbcTemplate;
  private final boolean hasChangedColumns;
  private final boolean hasHuoyuanOrderSyncColumn;

  public DsrwDao(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
    SchemaMeta schemaMeta = initSchemaMetaSafely();
    this.hasChangedColumns = schemaMeta.hasChangedColumns();
    this.hasHuoyuanOrderSyncColumn = schemaMeta.hasHuoyuanOrderSyncColumn();
  }

  private SchemaMeta initSchemaMetaSafely() {
    try {
      ensureRwPzColumns();
      ensureChangedColumns();
      ensureHuoyuanColumns();
      ensurePerformanceIndexes();
      return new SchemaMeta(detectChangedColumns(), hasColumn("qingka_wangke_huoyuan", "order_sync_kg"));
    } catch (Exception ex) {
      log.warn(
        "Skip dsrw schema bootstrap at startup because database is not ready: {}",
        ex.getMessage()
      );
      return new SchemaMeta(false, false);
    }
  }

  public void ensureCoreConfigs(Integer uid) {
    int safeUid = uid == null || uid <= 0 ? 1 : uid;
    String sql =
      "INSERT INTO qingka_wangke_rw_pz (rwbm, rwmc, rwlx, sfkq, zxzq, plsl, zdcs, px, kzcs, cjr, gxr) "
      + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, '{}', ?, ?) "
      + "ON DUPLICATE KEY UPDATE rwmc=VALUES(rwmc), rwlx=VALUES(rwlx), gxr=VALUES(gxr)";
    jdbcTemplate.update(sql, "tjddbm", "提交订单", "tjdd", 1, 10, 200, 5, 300, safeUid, safeUid);
    jdbcTemplate.update(sql, "jdtbbm", "同步进度", "jdtb", 1, 60, 500, 5, 200, safeUid, safeUid);
    jdbcTemplate.update(sql, "hytbbm", "货源同步", "hytb", 0, 300, 100, 3, 100, safeUid, safeUid);
    jdbcTemplate.update(sql, "dktbbm", "打卡同步", "dktb", 0, 600, 200, 3, 190, safeUid, safeUid);
  }

  public List<Map<String, Object>> listConfigs(String keyword, String rwlx, Integer sfkq) {
    StringBuilder sql = new StringBuilder(
      "SELECT id, rwbm, rwmc, rwlx, sfkq, zxzq, plsl, zdcs, px, kzcs, "
      + "DATE_FORMAT(gxsj, '%Y-%m-%d %H:%i:%s') AS gxsj "
      + "FROM qingka_wangke_rw_pz WHERE 1=1"
    );
    List<Object> args = new ArrayList<>();
    if (notBlank(keyword)) {
      sql.append(" AND (rwbm LIKE ? OR rwmc LIKE ?)");
      String like = "%" + keyword.trim() + "%";
      args.add(like);
      args.add(like);
    }
    if (notBlank(rwlx)) {
      sql.append(" AND rwlx=?");
      args.add(rwlx.trim());
    }
    if (sfkq != null) {
      sql.append(" AND sfkq=?");
      args.add(sfkq == 1 ? 1 : 0);
    }
    sql.append(" ORDER BY px DESC, id ASC");
    return jdbcTemplate.queryForList(sql.toString(), args.toArray());
  }

  public List<Map<String, Object>> listEnabledConfigs() {
    String sql =
      "SELECT id, rwbm, rwmc, rwlx, sfkq, zxzq, plsl, zdcs, px, kzcs "
      + "FROM qingka_wangke_rw_pz WHERE sfkq=1 ORDER BY px DESC, id ASC";
    return jdbcTemplate.queryForList(sql);
  }

  public Map<String, Object> findConfigByRwbm(String rwbm) {
    List<Map<String, Object>> rows =
      jdbcTemplate.queryForList("SELECT * FROM qingka_wangke_rw_pz WHERE rwbm=? LIMIT 1", rwbm);
    return rows.isEmpty() ? null : rows.get(0);
  }

  public Map<String, Object> findConfigById(Long id) {
    List<Map<String, Object>> rows =
      jdbcTemplate.queryForList("SELECT * FROM qingka_wangke_rw_pz WHERE id=? LIMIT 1", id);
    return rows.isEmpty() ? null : rows.get(0);
  }

  public Long createConfig(
    String rwbm,
    String rwmc,
    String rwlx,
    Integer sfkq,
    Integer zxzq,
    Integer plsl,
    Integer zdcs,
    Integer px,
    String kzcs,
    Integer uid
  ) {
    int safeUid = uid == null || uid <= 0 ? 1 : uid;
    jdbcTemplate.update(
      "INSERT INTO qingka_wangke_rw_pz (rwbm, rwmc, rwlx, sfkq, zxzq, plsl, zdcs, px, kzcs, cjr, gxr) "
      + "VALUES (?,?,?,?,?,?,?,?,?,?,?)",
      rwbm,
      rwmc,
      rwlx,
      sfkq,
      zxzq,
      plsl,
      zdcs,
      px,
      kzcs,
      safeUid,
      safeUid
    );
    Number id = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Number.class);
    return id == null ? 0L : id.longValue();
  }

  public int updateConfig(
    Long id,
    String rwbm,
    String rwmc,
    String rwlx,
    Integer sfkq,
    Integer zxzq,
    Integer plsl,
    Integer zdcs,
    Integer px,
    String kzcs,
    Integer uid
  ) {
    int safeUid = uid == null || uid <= 0 ? 1 : uid;
    return jdbcTemplate.update(
      "UPDATE qingka_wangke_rw_pz SET rwbm=?, rwmc=?, rwlx=?, sfkq=?, zxzq=?, plsl=?, zdcs=?, px=?, kzcs=?, gxr=? "
      + "WHERE id=? LIMIT 1",
      rwbm,
      rwmc,
      rwlx,
      sfkq,
      zxzq,
      plsl,
      zdcs,
      px,
      kzcs,
      safeUid,
      id
    );
  }

  public int updateConfigSwitch(String rwbm, int sfkq, Integer uid) {
    int safeUid = uid == null || uid <= 0 ? 1 : uid;
    return jdbcTemplate.update(
      "UPDATE qingka_wangke_rw_pz SET sfkq=?, gxr=? WHERE rwbm=? LIMIT 1",
      sfkq,
      safeUid,
      rwbm
    );
  }

  public int deleteConfigs(List<Long> ids) {
    if (ids == null || ids.isEmpty()) {
      return 0;
    }
    String sql = "DELETE FROM qingka_wangke_rw_pz WHERE id IN (" + placeholders(ids.size()) + ")";
    return jdbcTemplate.update(sql, ids.toArray());
  }

  public boolean sortConfig(Long id, String type) {
    List<Map<String, Object>> rows = jdbcTemplate.queryForList(
      "SELECT id, px FROM qingka_wangke_rw_pz ORDER BY px DESC, id ASC"
    );
    if (rows.size() < 2) {
      return true;
    }
    int index = -1;
    for (int i = 0; i < rows.size(); i++) {
      if (toLong(rows.get(i).get("id")) == id) {
        index = i;
        break;
      }
    }
    if (index < 0) {
      return false;
    }
    int targetIndex = "up".equalsIgnoreCase(type) ? index - 1 : index + 1;
    if (targetIndex < 0 || targetIndex >= rows.size()) {
      return true;
    }

    Map<String, Object> curr = rows.get(index);
    Map<String, Object> target = rows.get(targetIndex);
    long currId = toLong(curr.get("id"));
    long currPx = toLong(curr.get("px"));
    long targetId = toLong(target.get("id"));
    long targetPx = toLong(target.get("px"));
    if (currId <= 0 || targetId <= 0) {
      return false;
    }

    if (currPx == targetPx) {
      currPx = "up".equalsIgnoreCase(type) ? currPx + 1 : currPx - 1;
      jdbcTemplate.update("UPDATE qingka_wangke_rw_pz SET px=? WHERE id=? LIMIT 1", currPx, currId);
      return true;
    }
    jdbcTemplate.update("UPDATE qingka_wangke_rw_pz SET px=? WHERE id=? LIMIT 1", targetPx, currId);
    jdbcTemplate.update("UPDATE qingka_wangke_rw_pz SET px=? WHERE id=? LIMIT 1", currPx, targetId);
    return true;
  }

  public Map<String, Object> latestQueueStatus() {
    String sql = "SELECT tjdl, tbdl, pldl FROM qingka_wangke_rw_rz ORDER BY id DESC LIMIT 1";
    List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql);
    if (rows.isEmpty()) {
      Map<String, Object> empty = new LinkedHashMap<>();
      empty.put("tjdl", 0);
      empty.put("tbdl", 0);
      empty.put("pldl", 0);
      return empty;
    }
    return rows.get(0);
  }

  public long countLogs(String rwbm, String rwlx, String zt, String kssj, String jssj) {
    SqlAndParams sap = buildLogWhere(rwbm, rwlx, zt, kssj, jssj);
    String sql = "SELECT COUNT(1) AS c FROM qingka_wangke_rw_rz " + sap.sql;
    Number cnt = jdbcTemplate.queryForObject(sql, Number.class, sap.params.toArray());
    return cnt == null ? 0L : cnt.longValue();
  }

  public List<Map<String, Object>> listLogs(
    String rwbm,
    String rwlx,
    String zt,
    String kssj,
    String jssj,
    int page,
    int size
  ) {
    SqlAndParams sap = buildLogWhere(rwbm, rwlx, zt, kssj, jssj);
    int offset = Math.max(page - 1, 0) * size;
    String sql =
      "SELECT id, rwbm, rwmc, rwlx, zt, clsl, cgsl, sbsl, hsms, zxxx, tjdl, tbdl, pldl, "
      + "DATE_FORMAT(cfsj, '%Y-%m-%d %H:%i:%s') AS cfsj, "
      + "DATE_FORMAT(jssj, '%Y-%m-%d %H:%i:%s') AS jssj, cflx "
      + "FROM qingka_wangke_rw_rz "
      + sap.sql
      + " ORDER BY id DESC LIMIT ? OFFSET ?";
    List<Object> params = new ArrayList<>(sap.params);
    params.add(size);
    params.add(offset);
    return jdbcTemplate.queryForList(sql, params.toArray());
  }

  public Map<String, Object> findLogById(Long rzid) {
    String sql =
      "SELECT id, rwbm, rwmc, rwlx, zt, clsl, cgsl, sbsl, hsms, zxxx, "
      + "DATE_FORMAT(cfsj, '%Y-%m-%d %H:%i:%s') AS cfsj, "
      + "DATE_FORMAT(jssj, '%Y-%m-%d %H:%i:%s') AS jssj "
      + "FROM qingka_wangke_rw_rz WHERE id=? LIMIT 1";
    List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql, rzid);
    return rows.isEmpty() ? null : rows.get(0);
  }

  public Map<String, Object> countLogDetails(Long rzid) {
    String sql =
      "SELECT COUNT(1) AS qbsl, "
      + "SUM(CASE WHEN LOWER(mxzt)='success' THEN 1 ELSE 0 END) AS cgmxsl, "
      + "SUM(CASE WHEN LOWER(mxzt)='failed' THEN 1 ELSE 0 END) AS sbmxsl, "
      + "SUM(CASE WHEN LOWER(mxlx)='summary' THEN 1 ELSE 0 END) AS hzmxsl "
      + "FROM qingka_wangke_rw_rzmx WHERE rzid=?";
    List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql, rzid);
    return rows.isEmpty() ? Map.of() : rows.get(0);
  }

  public long countLogDetailsByFilter(Long rzid, String mxzt, boolean onlyChanged) {
    SqlAndParams sap = buildDetailWhere(rzid, mxzt, onlyChanged);
    String sql = "SELECT COUNT(1) AS c FROM qingka_wangke_rw_rzmx " + sap.sql;
    Number cnt = jdbcTemplate.queryForObject(sql, Number.class, sap.params.toArray());
    return cnt == null ? 0L : cnt.longValue();
  }

  public List<Map<String, Object>> listLogDetails(
    Long rzid,
    String mxzt,
    boolean onlyChanged,
    int page,
    int size
  ) {
    SqlAndParams sap = buildDetailWhere(rzid, mxzt, onlyChanged);
    int safePage = Math.max(page, 1);
    int safeSize = Math.max(size, 1);
    int offset = (safePage - 1) * safeSize;
    String sql;
    if (hasChangedColumns) {
      sql =
        "SELECT id, rzid, rwbm, ddid, mxzt, mxlx, nr, `status`, "
        + "order_status AS orderStatus, order_process AS orderProcess, "
        + "order_remarks AS orderRemarks, xqjson, "
        + "DATE_FORMAT(cjsj, '%Y-%m-%d %H:%i:%s') AS cjsj "
        + "FROM qingka_wangke_rw_rzmx "
        + sap.sql
        + " ORDER BY id DESC LIMIT ? OFFSET ?";
    } else {
      sql =
        "SELECT id, rzid, rwbm, ddid, mxzt, mxlx, nr, xqjson, "
        + "DATE_FORMAT(cjsj, '%Y-%m-%d %H:%i:%s') AS cjsj "
        + "FROM qingka_wangke_rw_rzmx "
        + sap.sql
        + " ORDER BY id DESC LIMIT ? OFFSET ?";
    }
    List<Object> params = new ArrayList<>(sap.params);
    params.add(safeSize);
    params.add(offset);
    return jdbcTemplate.queryForList(sql, params.toArray());
  }

  public long createRunLog(
    String rwbm,
    String rwmc,
    String rwlx,
    String cflx,
    int tjdl,
    int tbdl,
    int pldl
  ) {
    jdbcTemplate.update(
      "INSERT INTO qingka_wangke_rw_rz (rwbm, rwmc, rwlx, zt, clsl, cgsl, sbsl, hsms, zxxx, tjdl, tbdl, pldl, cfsj, cflx, cjr, cjsj) "
      + "VALUES (?, ?, ?, 'running', 0, 0, 0, 0, '', ?, ?, ?, NOW(), ?, 1, NOW())",
      rwbm,
      rwmc,
      rwlx,
      tjdl,
      tbdl,
      pldl,
      cflx
    );
    Number id = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Number.class);
    return id == null ? 0L : id.longValue();
  }

  public int finishRunLog(
    long rzid,
    String zt,
    int clsl,
    int cgsl,
    int sbsl,
    long hsms,
    String zxxx,
    int tjdl,
    int tbdl,
    int pldl
  ) {
    return jdbcTemplate.update(
      "UPDATE qingka_wangke_rw_rz SET zt=?, clsl=?, cgsl=?, sbsl=?, hsms=?, zxxx=?, jssj=NOW(), tjdl=?, tbdl=?, pldl=? WHERE id=? LIMIT 1",
      zt,
      clsl,
      cgsl,
      sbsl,
      hsms,
      zxxx,
      tjdl,
      tbdl,
      pldl,
      rzid
    );
  }

  public int addRunLogDetail(
    long rzid,
    String rwbm,
    Integer ddid,
    String mxzt,
    String mxlx,
    String nr,
    int status,
    String orderStatus,
    String orderProcess,
    String orderRemarks,
    String xqjson
  ) {
    if (hasChangedColumns) {
      return jdbcTemplate.update(
        "INSERT INTO qingka_wangke_rw_rzmx (rzid, rwbm, ddid, mxzt, mxlx, nr, `status`, order_status, order_process, order_remarks, xqjson, cjsj) "
        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NOW())",
        rzid,
        rwbm,
        ddid,
        mxzt,
        mxlx,
        nr,
        status,
        orderStatus,
        orderProcess,
        orderRemarks,
        xqjson
      );
    }
    return jdbcTemplate.update(
      "INSERT INTO qingka_wangke_rw_rzmx (rzid, rwbm, ddid, mxzt, mxlx, nr, xqjson, cjsj) VALUES (?, ?, ?, ?, ?, ?, ?, NOW())",
      rzid,
      rwbm,
      ddid,
      mxzt,
      mxlx,
      nr,
      xqjson
    );
  }

  public boolean hasChangedColumns() {
    return hasChangedColumns;
  }

  public boolean hasHuoyuanOrderSyncColumn() {
    return hasHuoyuanOrderSyncColumn;
  }

  public boolean isOrderHuoyuanSyncEnabled(Integer oid) {
    if (oid == null || oid <= 0) {
      return false;
    }
    try {
      Integer count;
      if (hasHuoyuanOrderSyncColumn) {
        count = jdbcTemplate.queryForObject(
          """
          SELECT COUNT(1)
          FROM qingka_wangke_order o
          INNER JOIN qingka_wangke_huoyuan h ON h.hid = o.hid
          WHERE o.oid = ?
            AND COALESCE(h.order_sync_kg, 1) = 1
          """,
          Integer.class,
          oid
        );
      } else {
        count = jdbcTemplate.queryForObject(
          """
          SELECT COUNT(1)
          FROM qingka_wangke_order o
          INNER JOIN qingka_wangke_huoyuan h ON h.hid = o.hid
          WHERE o.oid = ?
          """,
          Integer.class,
          oid
        );
      }
      return count != null && count > 0;
    } catch (Exception ex) {
      log.warn("Check order sync switch failed, oid={}, reason={}", oid, ex.getMessage());
      return true;
    }
  }

  public int deleteExpiredLogDetails(int retentionDays, int batchSize) {
    int safeDays = Math.max(retentionDays, 1);
    int safeBatchSize = Math.max(batchSize, 1);
    Timestamp cutoff = Timestamp.valueOf(LocalDateTime.now().minusDays(safeDays));
    return jdbcTemplate.update(
      """
      DELETE m
      FROM qingka_wangke_rw_rzmx m
      INNER JOIN (
        SELECT id
        FROM qingka_wangke_rw_rz
        WHERE cfsj < ?
        ORDER BY id ASC
        LIMIT ?
      ) r ON r.id = m.rzid
      """,
      cutoff,
      safeBatchSize
    );
  }

  public int deleteExpiredLogs(int retentionDays, int batchSize) {
    int safeDays = Math.max(retentionDays, 1);
    int safeBatchSize = Math.max(batchSize, 1);
    Timestamp cutoff = Timestamp.valueOf(LocalDateTime.now().minusDays(safeDays));
    return jdbcTemplate.update(
      """
      DELETE FROM qingka_wangke_rw_rz
      WHERE id IN (
        SELECT id
        FROM (
          SELECT id
          FROM qingka_wangke_rw_rz
          WHERE cfsj < ?
          ORDER BY id ASC
          LIMIT ?
        ) t
      )
      """,
      cutoff,
      safeBatchSize
    );
  }

  public int deleteOrphanLogDetails(int batchSize) {
    int safeBatchSize = Math.max(batchSize, 1);
    return jdbcTemplate.update(
      """
      DELETE FROM qingka_wangke_rw_rzmx
      WHERE id IN (
        SELECT id
        FROM (
          SELECT m.id
          FROM qingka_wangke_rw_rzmx m
          LEFT JOIN qingka_wangke_rw_rz r ON r.id = m.rzid
          WHERE r.id IS NULL
          ORDER BY m.id ASC
          LIMIT ?
        ) t
      )
      """,
      safeBatchSize
    );
  }

  private SqlAndParams buildLogWhere(String rwbm, String rwlx, String zt, String kssj, String jssj) {
    StringBuilder where = new StringBuilder("WHERE 1=1");
    List<Object> params = new ArrayList<>();
    if (notBlank(rwbm)) {
      where.append(" AND rwbm=?");
      params.add(rwbm.trim());
    }
    if (notBlank(rwlx)) {
      where.append(" AND rwlx=?");
      params.add(rwlx.trim());
    }
    if (notBlank(zt)) {
      where.append(" AND zt=?");
      params.add(zt.trim());
    }
    if (notBlank(kssj)) {
      where.append(" AND cfsj>=?");
      params.add(kssj.trim());
    }
    if (notBlank(jssj)) {
      where.append(" AND cfsj<=?");
      params.add(jssj.trim());
    }
    return new SqlAndParams(where.toString(), params);
  }

  private SqlAndParams buildDetailWhere(Long rzid, String mxzt, boolean onlyChanged) {
    StringBuilder where = new StringBuilder("WHERE rzid=?");
    List<Object> params = new ArrayList<>();
    params.add(rzid);
    String safeMxzt = normalizeMxzt(mxzt);
    if ("success".equals(safeMxzt)) {
      where.append(" AND mxzt='success'");
    } else if ("failed".equals(safeMxzt)) {
      where.append(" AND mxzt='failed'");
    } else if ("summary".equals(safeMxzt)) {
      where.append(" AND mxlx='summary'");
    }
    if (onlyChanged && hasChangedColumns) {
      where.append(" AND `status`=1");
    }
    return new SqlAndParams(where.toString(), params);
  }

  private String normalizeMxzt(String mxzt) {
    if (!notBlank(mxzt)) {
      return "all";
    }
    String t = mxzt.trim().toLowerCase();
    return switch (t) {
      case "cg", "success" -> "success";
      case "sb", "failed", "error" -> "failed";
      case "hz", "summary" -> "summary";
      default -> "all";
    };
  }

  private void ensureRwPzColumns() {
    ensureColumn(
      "qingka_wangke_rw_pz",
      "px",
      "ALTER TABLE `qingka_wangke_rw_pz` ADD COLUMN `px` int(11) NOT NULL DEFAULT 0 COMMENT 'sort weight, larger comes first' AFTER `zdcs`"
    );
  }

  private void ensureChangedColumns() {
    ensureColumn(
      "qingka_wangke_rw_rzmx",
      "status",
      "ALTER TABLE `qingka_wangke_rw_rzmx` ADD COLUMN `status` tinyint(1) NOT NULL DEFAULT 0 COMMENT 'change flag, 1=changed 0=unchanged' AFTER `nr`"
    );
    ensureColumn(
      "qingka_wangke_rw_rzmx",
      "order_status",
      "ALTER TABLE `qingka_wangke_rw_rzmx` ADD COLUMN `order_status` varchar(255) NOT NULL DEFAULT '' COMMENT 'order status after change' AFTER `status`"
    );
    ensureColumn(
      "qingka_wangke_rw_rzmx",
      "order_process",
      "ALTER TABLE `qingka_wangke_rw_rzmx` ADD COLUMN `order_process` varchar(255) NOT NULL DEFAULT '' COMMENT 'order process after change' AFTER `order_status`"
    );
    ensureColumn(
      "qingka_wangke_rw_rzmx",
      "order_remarks",
      "ALTER TABLE `qingka_wangke_rw_rzmx` ADD COLUMN `order_remarks` text COMMENT 'order remarks after change' AFTER `order_process`"
    );
  }

  private void ensureHuoyuanColumns() {
    ensureColumn(
      "qingka_wangke_huoyuan",
      "order_sync_kg",
      "ALTER TABLE `qingka_wangke_huoyuan` ADD COLUMN `order_sync_kg` tinyint(1) NOT NULL DEFAULT 1 COMMENT 'order sync switch: 1=on 0=off' AFTER `status`"
    );
  }

  private void ensurePerformanceIndexes() {
    ensureIndex(
      "qingka_wangke_order",
      "idx_dockstatus_oid",
      "CREATE INDEX `idx_dockstatus_oid` ON `qingka_wangke_order` (`dockstatus`, `oid`)"
    );
    ensureIndex(
      "qingka_wangke_order",
      "idx_dockstatus_status_oid",
      "CREATE INDEX `idx_dockstatus_status_oid` ON `qingka_wangke_order` (`dockstatus`, `status`, `oid`)"
    );
    ensureIndex(
      "qingka_wangke_rw_rzmx",
      "idx_rzid_status",
      "CREATE INDEX `idx_rzid_status` ON `qingka_wangke_rw_rzmx` (`rzid`, `status`)"
    );
  }

  private void ensureColumn(String table, String column, String ddl) {
    String sql =
      "SELECT COUNT(*) FROM information_schema.COLUMNS "
      + "WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME=? AND COLUMN_NAME=?";
    Integer cnt = jdbcTemplate.queryForObject(sql, Integer.class, table, column);
    if (cnt != null && cnt > 0) {
      return;
    }
    try {
      jdbcTemplate.execute(ddl);
    } catch (Exception ignore) {
      // ignore permission/migration conflicts
    }
  }

  private void ensureIndex(String table, String indexName, String ddl) {
    if (hasIndex(table, indexName)) {
      return;
    }
    try {
      jdbcTemplate.execute(ddl);
    } catch (Exception ignore) {
      // ignore permission/migration conflicts
    }
  }

  private boolean detectChangedColumns() {
    return hasColumn("qingka_wangke_rw_rzmx", "status")
      && hasColumn("qingka_wangke_rw_rzmx", "order_status")
      && hasColumn("qingka_wangke_rw_rzmx", "order_process")
      && hasColumn("qingka_wangke_rw_rzmx", "order_remarks");
  }

  private boolean hasColumn(String table, String column) {
    String sql =
      "SELECT COUNT(*) FROM information_schema.COLUMNS "
      + "WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME=? AND COLUMN_NAME=?";
    Integer cnt = jdbcTemplate.queryForObject(sql, Integer.class, table, column);
    return cnt != null && cnt > 0;
  }

  private boolean hasIndex(String table, String indexName) {
    String sql =
      "SELECT COUNT(*) FROM information_schema.STATISTICS "
      + "WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME=? AND INDEX_NAME=?";
    Integer cnt = jdbcTemplate.queryForObject(sql, Integer.class, table, indexName);
    return cnt != null && cnt > 0;
  }

  private String placeholders(int size) {
    return String.join(",", java.util.Collections.nCopies(size, "?"));
  }

  private boolean notBlank(String value) {
    return value != null && !value.trim().isEmpty();
  }

  private long toLong(Object raw) {
    if (raw == null) {
      return 0L;
    }
    if (raw instanceof Number number) {
      return number.longValue();
    }
    try {
      String text = String.valueOf(raw).trim();
      return text.isEmpty() ? 0L : Long.parseLong(text);
    } catch (Exception ignore) {
      return 0L;
    }
  }

  private record SqlAndParams(String sql, List<Object> params) {}

  private record SchemaMeta(boolean hasChangedColumns, boolean hasHuoyuanOrderSyncColumn) {}
}


