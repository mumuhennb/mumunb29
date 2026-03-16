package com.qingka.minimal.zxcz.spfl.mapper;

import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class SpflMap {
  private final JdbcTemplate jdbcTemplate;

  public SpflMap(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  public List<Map<String, Object>> queryForList(String sql, Object... args) {
    return jdbcTemplate.queryForList(sql, args);
  }

  public int update(String sql, Object... args) {
    return jdbcTemplate.update(sql, args);
  }

  public <T> T queryForObject(String sql, Class<T> requiredType, Object... args) {
    return jdbcTemplate.queryForObject(sql, requiredType, args);
  }

  public Map<String, Object> selectUserByUid(Integer uid) {
    List<Map<String, Object>> rows = jdbcTemplate.queryForList(
      "SELECT uid, addprice FROM qingka_wangke_user WHERE uid = ? LIMIT 1",
      uid
    );
    return rows.isEmpty() ? null : rows.get(0);
  }
}
