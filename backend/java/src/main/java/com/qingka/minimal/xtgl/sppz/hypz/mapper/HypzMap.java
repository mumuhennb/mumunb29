package com.qingka.minimal.xtgl.sppz.hypz.mapper;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

@Repository("xtglSppzHypzMap")
public class HypzMap {
  private final JdbcTemplate jdbc;
  private final Map<String, Boolean> columnExistsCache = new ConcurrentHashMap<>();

  public HypzMap(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
    ensureHuoyuanOrderSyncColumn();
    ensureHuoyuanBizCategoryColumn();
    ensureHuoyuanGoodsColumn();
  }

  public Long countByFilter(String whereSql, List<Object> args) {
    String sql = "SELECT COUNT(*) FROM qingka_wangke_huoyuan " + whereSql;
    Long total = jdbc.queryForObject(sql, Long.class, args.toArray());
    return total == null ? 0L : total;
  }

  public List<Map<String, Object>> queryForList(String sql, Object... args) {
    return jdbc.queryForList(sql, args);
  }

  public List<Map<String, Object>> queryForList(String sql, List<Object> args) {
    return jdbc.queryForList(sql, args.toArray());
  }

  public Map<String, Object> queryOne(String sql, Object... args) {
    List<Map<String, Object>> rows = jdbc.queryForList(sql, args);
    return rows.isEmpty() ? null : rows.get(0);
  }

  public int update(String sql, Object... args) {
    return jdbc.update(sql, args);
  }

  public void execute(String sql) {
    jdbc.execute(sql);
  }

  public Integer insertAndReturnKey(String sql, List<Object> values) {
    KeyHolder keyHolder = new GeneratedKeyHolder();
    jdbc.update(
      connection -> {
        PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
        for (int i = 0; i < values.size(); i++) {
          ps.setObject(i + 1, values.get(i));
        }
        return ps;
      },
      keyHolder
    );
    Number key = keyHolder.getKey();
    return key == null ? null : key.intValue();
  }

  public boolean hasColumn(String tableName, String columnName) {
    String cacheKey = tableName + "." + columnName;
    Boolean cached = columnExistsCache.get(cacheKey);
    if (cached != null) {
      return cached;
    }

    Integer count = jdbc.queryForObject(
      "SELECT COUNT(*) FROM information_schema.COLUMNS "
        + "WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME=? AND COLUMN_NAME=?",
      Integer.class,
      tableName,
      columnName
    );
    boolean exists = count != null && count > 0;
    columnExistsCache.put(cacheKey, exists);
    return exists;
  }

  public void clearColumnCache() {
    columnExistsCache.clear();
  }

  private void ensureHuoyuanOrderSyncColumn() {
    try {
      if (hasColumn("qingka_wangke_huoyuan", "order_sync_kg")) {
        return;
      }
      jdbc.execute(
        "ALTER TABLE `qingka_wangke_huoyuan` "
          + "ADD COLUMN `order_sync_kg` tinyint(1) NOT NULL DEFAULT 1 COMMENT '璁㈠崟鍚屾寮€鍏筹細1寮€0鍏? AFTER `status`"
      );
      clearColumnCache();
    } catch (Exception ignore) {
      // ignore DDL errors to keep compatibility with restricted DB accounts
    }
  }

  private void ensureHuoyuanBizCategoryColumn() {
    try {
      if (hasColumn("qingka_wangke_huoyuan", "biz_category")) {
        return;
      }
      jdbc.execute(
        "ALTER TABLE `qingka_wangke_huoyuan` "
          + "ADD COLUMN `biz_category` varchar(32) NULL DEFAULT 'wangke' COMMENT '澶х被锛歸angke/lunwen/daka/yundong/gaizhangbingli/qiangguo' AFTER `pt`"
      );
      clearColumnCache();
    } catch (Exception ignore) {
      // ignore DDL errors to keep compatibility with restricted DB accounts
    }
  }

  private void ensureHuoyuanGoodsColumn() {
    try {
      if (!hasColumn("qingka_wangke_huoyuan", "goods_pz")) {
        jdbc.execute(
          "ALTER TABLE `qingka_wangke_huoyuan` "
            + "ADD COLUMN `goods_pz` json DEFAULT NULL COMMENT '通用商品/价格配置JSON' AFTER `qiehuanxiangmu_pz`"
        );
        clearColumnCache();
      }
    } catch (Exception ignore) {
      // ignore DDL errors to keep compatibility with restricted DB accounts
    }
  }

  public List<Map<String, Object>> queryDistinctTypesFromHuoyuan() {
    return jdbc.queryForList(
      "SELECT DISTINCT pt AS value FROM qingka_wangke_huoyuan WHERE pt IS NOT NULL AND pt <> ''"
    );
  }

  public List<Map<String, Object>> queryDistinctTypesFromHuoyuanpz() {
    return jdbc.queryForList(
      "SELECT DISTINCT `type` AS value FROM qingka_wangke_huoyuanpz WHERE `type` IS NOT NULL AND `type` <> ''"
    );
  }

  public List<Map<String, Object>> queryTypeAuthModes() {
    return jdbc.queryForList(
      "SELECT h.pt, h.rzfs FROM qingka_wangke_huoyuan h "
        + "INNER JOIN (SELECT pt, MAX(hid) AS max_hid FROM qingka_wangke_huoyuan "
        + "WHERE pt IS NOT NULL AND pt <> '' GROUP BY pt) latest "
        + "ON h.pt = latest.pt AND h.hid = latest.max_hid"
    );
  }

  public List<Map<String, Object>> queryBalanceRows(List<Integer> ids, boolean hasYueKg, boolean hasYuePz) {
    StringBuilder sql = new StringBuilder();
    sql.append("SELECT hid, pt, name, url, user, pass, token, cookie, ");
    sql.append(hasYueKg ? "CAST(yue_kg AS UNSIGNED) AS yue_kg, " : "0 AS yue_kg, ");
    sql.append(hasYuePz ? "CAST(yue_pz AS CHAR) AS yue_pz " : "'{}' AS yue_pz ");
    sql.append("FROM qingka_wangke_huoyuan");

    if (ids == null || ids.isEmpty()) {
      return jdbc.queryForList(sql.toString());
    }

    String placeholders = String.join(",", java.util.Collections.nCopies(ids.size(), "?"));
    sql.append(" WHERE hid IN (").append(placeholders).append(")");
    return jdbc.queryForList(sql.toString(), ids.toArray());
  }

  public int deleteByIds(List<Integer> ids) {
    if (ids == null || ids.isEmpty()) {
      return 0;
    }
    String placeholders = String.join(",", java.util.Collections.nCopies(ids.size(), "?"));
    return jdbc.update("DELETE FROM qingka_wangke_huoyuan WHERE hid IN (" + placeholders + ")", ids.toArray());
  }

  public int deleteByHid(Integer hid) {
    return jdbc.update("DELETE FROM qingka_wangke_huoyuan WHERE hid = ? LIMIT 1", hid);
  }

  public List<Map<String, Object>> pageList(String selectSql, String whereSql, List<Object> args, int offset, int size) {
    List<Object> allArgs = new ArrayList<>(args);
    allArgs.add(offset);
    allArgs.add(size);
    String sql = selectSql + " FROM qingka_wangke_huoyuan " + whereSql + " ORDER BY hid ASC LIMIT ?, ?";
    return jdbc.queryForList(sql, allArgs.toArray());
  }
}

