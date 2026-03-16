package com.qingka.minimal.grzx.zxcz.mapper;

import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class ZxczMap {
  private final JdbcTemplate jdbcTemplate;

  public ZxczMap(JdbcTemplate jdbcTemplate) {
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

  public Integer queryForInt(String sql, Object... args) {
    return jdbcTemplate.queryForObject(sql, Integer.class, args);
  }

  public Map<String, Object> selectUserByUid(Integer uid) {
    String sql =
      "SELECT uid,uuid,`user`,qq,wx,money,notice,`czAuth` AS cz_auth FROM qingka_wangke_user WHERE uid=? LIMIT 1";
    List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql, uid);
    return rows.isEmpty() ? null : rows.get(0);
  }

  public Map<String, Object> selectParentByUid(Integer uid) {
    if (uid == null || uid <= 0) {
      return null;
    }
    String sql = "SELECT uid,`user`,qq,wx,money,notice FROM qingka_wangke_user WHERE uid=? LIMIT 1";
    List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql, uid);
    return rows.isEmpty() ? null : rows.get(0);
  }

  public String findConfigValue(String key) {
    String sql = "SELECT `k`,`v` FROM qingka_wangke_config WHERE `k`=? OR `v`=? LIMIT 1";
    List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql, key, key);
    if (rows.isEmpty()) {
      return null;
    }

    Map<String, Object> row = rows.get(0);
    String k = row.get("k") == null ? null : String.valueOf(row.get("k")).trim();
    String v = row.get("v") == null ? null : String.valueOf(row.get("v")).trim();

    if (key.equals(k)) {
      return v;
    }
    if (key.equals(v)) {
      return k;
    }
    return v;
  }

  public void insertLog(Integer uid, String type, String text, String money, String ip, String addtime) {
    String sql = "INSERT INTO qingka_wangke_log(uid,type,text,money,ip,addtime) VALUES(?,?,?,?,?,?)";
    jdbcTemplate.update(sql, uid, type, text, money, ip, addtime);
  }
}
