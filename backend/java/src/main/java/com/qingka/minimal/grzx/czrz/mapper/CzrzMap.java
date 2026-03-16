package com.qingka.minimal.grzx.czrz.mapper;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class CzrzMap {
  private final JdbcTemplate jdbcTemplate;

  public CzrzMap(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  public Map<String, Object> selectUserByUid(Integer uid) {
    List<Map<String, Object>> rows = jdbcTemplate.queryForList(
      "SELECT uid,`user`,name FROM qingka_wangke_user WHERE uid=? LIMIT 1",
      uid
    );
    return rows.isEmpty() ? null : rows.get(0);
  }

  public long countLogs(String whereSql, List<Object> whereArgs) {
    String sql = "SELECT COUNT(*) FROM qingka_wangke_log l" + whereSql;
    Long count = jdbcTemplate.queryForObject(sql, Long.class, whereArgs.toArray());
    return count == null ? 0L : count;
  }

  public List<Map<String, Object>> selectLogs(String whereSql, List<Object> whereArgs, int offset, int limit) {
    List<Object> args = new ArrayList<>(whereArgs);
    args.add(offset);
    args.add(limit);

    String sql =
      "SELECT l.id,l.uid,l.`type`,l.`text`,l.money,l.smoney,l.ip,l.city,l.address,"
        + " COALESCE(DATE_FORMAT(l.addtime, '%Y-%m-%d %H:%i:%s'), LEFT(IFNULL(l.addtime,''), 19), '') AS addtime"
        + " FROM qingka_wangke_log l"
        + whereSql
        + " ORDER BY l.id DESC LIMIT ?,?";

    return jdbcTemplate.queryForList(sql, args.toArray());
  }

  public List<Map<String, Object>> selectLogsForExport(String whereSql, List<Object> whereArgs, int limit) {
    List<Object> args = new ArrayList<>(whereArgs);
    args.add(limit);

    String sql =
      "SELECT l.id,l.uid,l.`type`,l.`text`,l.money,l.smoney,l.ip,l.city,l.address,"
        + " COALESCE(DATE_FORMAT(l.addtime, '%Y-%m-%d %H:%i:%s'), LEFT(IFNULL(l.addtime,''), 19), '') AS addtime"
        + " FROM qingka_wangke_log l"
        + whereSql
        + " ORDER BY l.id DESC LIMIT ?";

    return jdbcTemplate.queryForList(sql, args.toArray());
  }

  public Map<String, Object> selectLogById(String whereSql, List<Object> whereArgs, Integer id) {
    List<Object> args = new ArrayList<>(whereArgs);
    args.add(id);

    String sql =
      "SELECT l.id,l.uid,l.`type`,l.`text`,l.money,l.smoney,l.ip,l.city,l.address,"
        + " COALESCE(DATE_FORMAT(l.addtime, '%Y-%m-%d %H:%i:%s'), LEFT(IFNULL(l.addtime,''), 19), '') AS addtime"
        + " FROM qingka_wangke_log l"
        + whereSql
        + " AND l.id=? LIMIT 1";

    List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql, args.toArray());
    return rows.isEmpty() ? null : rows.get(0);
  }

  public List<String> listDistinctTypes(String whereSql, List<Object> whereArgs, int limit) {
    List<Object> args = new ArrayList<>(whereArgs);
    args.add(limit);
    String sql =
      "SELECT l.`type` FROM qingka_wangke_log l"
        + whereSql
        + " AND IFNULL(TRIM(l.`type`),'')<>''"
        + " GROUP BY l.`type` ORDER BY MAX(l.id) DESC LIMIT ?";
    return jdbcTemplate.query(sql, (rs, rowNum) -> rs.getString("type"), args.toArray());
  }

  public int deleteLogs(String whereSql, List<Object> whereArgs) {
    String sql = "DELETE l FROM qingka_wangke_log l" + whereSql;
    return jdbcTemplate.update(sql, whereArgs.toArray());
  }
}
