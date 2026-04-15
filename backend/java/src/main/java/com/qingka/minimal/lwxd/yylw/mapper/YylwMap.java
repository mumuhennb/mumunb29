package com.qingka.minimal.lwxd.yylw.mapper;

import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

@Repository("lwxdYylwMap")
public class YylwMap {
  private final JdbcTemplate jdbc;

  public YylwMap(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  public List<Map<String, Object>> queryForList(String sql, Object... args) {
    return jdbc.queryForList(sql, args);
  }

  public <T> T queryForObject(String sql, Class<T> requiredType, Object... args) {
    return jdbc.queryForObject(sql, requiredType, args);
  }

  public int update(String sql, Object... args) {
    return jdbc.update(sql, args);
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

  public Number insertAndReturnKey(String sql, String keyName, Object... args) {
    KeyHolder holder = new GeneratedKeyHolder();
    jdbc.update(
      connection -> {
        var ps = connection.prepareStatement(sql, new String[] { keyName });
        for (int i = 0; i < args.length; i++) {
          ps.setObject(i + 1, args[i]);
        }
        return ps;
      },
      holder
    );
    return holder.getKey();
  }
}
