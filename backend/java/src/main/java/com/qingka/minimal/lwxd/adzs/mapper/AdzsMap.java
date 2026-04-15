package com.qingka.minimal.lwxd.adzs.mapper;

import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository("lwxdAdzsMap")
public class AdzsMap {
  private final JdbcTemplate jdbc;

  public AdzsMap(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  public List<Map<String, Object>> queryForList(String sql, Object... args) {
    return jdbc.queryForList(sql, args);
  }

  public Map<String, Object> queryOne(String sql, Object... args) {
    List<Map<String, Object>> rows = queryForList(sql, args);
    return rows.isEmpty() ? null : rows.get(0);
  }

  public <T> T queryForObject(String sql, Class<T> requiredType, Object... args) {
    return jdbc.queryForObject(sql, requiredType, args);
  }

  public int update(String sql, Object... args) {
    return jdbc.update(sql, args);
  }

  public void execute(String sql) {
    jdbc.execute(sql);
  }

  public int count(String sql, Object... args) {
    Integer out = jdbc.queryForObject(sql, Integer.class, args);
    return out == null ? 0 : out;
  }

  public boolean hasTable(String tableName) {
    Integer out = jdbc.queryForObject(
      "SELECT COUNT(1) FROM information_schema.TABLES WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME=?",
      Integer.class,
      tableName
    );
    return out != null && out > 0;
  }

  public boolean hasColumn(String tableName, String columnName) {
    Integer out = jdbc.queryForObject(
      "SELECT COUNT(1) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME=? AND COLUMN_NAME=?",
      Integer.class,
      tableName,
      columnName
    );
    return out != null && out > 0;
  }
}

