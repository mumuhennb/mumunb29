package com.qingka.minimal.xtgl.tzpz.tdzh.mapper;

import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository("xtglTzpzTdzhMap")
public class TdzhMap {
  private final JdbcTemplate jdbc;

  public TdzhMap(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  public List<Map<String, Object>> queryForList(String sql, Object... args) {
    return jdbc.queryForList(sql, args);
  }

  public long queryForLong(String sql, Object... args) {
    Long value = jdbc.queryForObject(sql, Long.class, args);
    return value == null ? 0L : value;
  }

  public int update(String sql, Object... args) {
    return jdbc.update(sql, args);
  }
}

