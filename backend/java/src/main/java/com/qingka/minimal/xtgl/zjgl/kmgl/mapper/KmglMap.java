package com.qingka.minimal.xtgl.zjgl.kmgl.mapper;

import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository("xtglZjglKmglMap")
public class KmglMap {
  private final JdbcTemplate jdbcTemplate;

  public KmglMap(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  public List<Map<String, Object>> queryForList(String sql, Object... args) {
    return jdbcTemplate.queryForList(sql, args);
  }

  public long queryForLong(String sql, Object... args) {
    Long value = jdbcTemplate.queryForObject(sql, Long.class, args);
    return value == null ? 0L : value;
  }

  public int update(String sql, Object... args) {
    return jdbcTemplate.update(sql, args);
  }
}
