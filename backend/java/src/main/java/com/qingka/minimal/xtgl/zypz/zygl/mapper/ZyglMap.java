package com.qingka.minimal.xtgl.zypz.zygl.mapper;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

@Repository("xtglZypzZyglMap")
public class ZyglMap {
  private final JdbcTemplate jdbc;

  public ZyglMap(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  public List<Map<String, Object>> queryForList(String sql, Object... args) {
    return jdbc.queryForList(sql, args);
  }

  public List<Map<String, Object>> queryForList(String sql, List<Object> args) {
    return jdbc.queryForList(sql, args.toArray());
  }

  public Long queryForLong(String sql, Object... args) {
    Long value = jdbc.queryForObject(sql, Long.class, args);
    return value == null ? 0L : value;
  }

  public Integer queryForInteger(String sql, Object... args) {
    return jdbc.queryForObject(sql, Integer.class, args);
  }

  public int update(String sql, Object... args) {
    return jdbc.update(sql, args);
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
}



