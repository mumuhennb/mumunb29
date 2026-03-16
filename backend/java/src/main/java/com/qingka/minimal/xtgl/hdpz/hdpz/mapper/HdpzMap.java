package com.qingka.minimal.xtgl.hdpz.hdpz.mapper;

import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository("xtglHdpzHdpzMap")
public class HdpzMap {
  private final JdbcTemplate jdbc;

  public HdpzMap(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  public List<Map<String, Object>> queryForList(String sql, Object... args) {
    return jdbc.queryForList(sql, args);
  }

  public Long queryForLong(String sql, Object... args) {
    Long value = jdbc.queryForObject(sql, Long.class, args);
    return value == null ? 0L : value;
  }

  public Integer queryForInteger(String sql, Object... args) {
    return jdbc.queryForObject(sql, Integer.class, args);
  }

  public Object queryForObject(String sql, Class<?> requiredType, Object... args) {
    return jdbc.queryForObject(sql, requiredType, args);
  }

  public Map<String, Object> queryForMap(String sql, Object... args) {
    return jdbc.queryForMap(sql, args);
  }

  public int update(String sql, Object... args) {
    return jdbc.update(sql, args);
  }
}
