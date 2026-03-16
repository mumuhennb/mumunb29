package com.qingka.minimal.xtgl.jcpz.wzsz.dao;

import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class WzszDao {
  private final JdbcTemplate jdbcTemplate;

  public WzszDao(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  public List<Map<String, Object>> selectAll() {
    String sql = "select `k`, `v` from qingka_wangke_config";
    return jdbcTemplate.queryForList(sql);
  }

  public int upsertByConfigKey(String key, String value) {
    String sql = "insert into qingka_wangke_config (`v`,`k`) values (?, ?) on duplicate key update `k` = ?";
    return jdbcTemplate.update(sql, key, value, value);
  }
}
