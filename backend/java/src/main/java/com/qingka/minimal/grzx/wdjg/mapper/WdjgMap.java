package com.qingka.minimal.grzx.wdjg.mapper;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class WdjgMap {
  private final JdbcTemplate jdbcTemplate;

  public WdjgMap(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  public Map<String, Object> selectUserByUid(Integer uid) {
    List<Map<String, Object>> rows = jdbcTemplate.queryForList(
      "SELECT uid,addprice FROM qingka_wangke_user WHERE uid=? LIMIT 1",
      uid
    );
    return rows.isEmpty() ? null : rows.get(0);
  }

  public List<Map<String, Object>> selectFenleiOptions() {
    return jdbcTemplate.queryForList(
      "SELECT CAST(id AS CHAR) AS id,name FROM qingka_wangke_fenlei WHERE status=1 ORDER BY sort ASC,id ASC"
    );
  }

  public long countClasses(String whereSql, List<Object> whereArgs) {
    String sql = "SELECT COUNT(*) FROM qingka_wangke_class qkc" + whereSql;
    Long count = jdbcTemplate.queryForObject(sql, Long.class, whereArgs.toArray());
    return count == null ? 0L : count;
  }

  public List<Map<String, Object>> selectClassPricePage(
    String whereSql,
    List<Object> whereArgs,
    int offset,
    int limit
  ) {
    List<Object> args = new ArrayList<>(whereArgs);
    args.add(offset);
    args.add(limit);
    String sql =
      "SELECT qkc.sort,qkc.cid,qkc.fenlei,qkf.name AS fenlei_name,qkc.name,qkc.content,qkc.status,qkc.price,qkc.addtime "
        + "FROM qingka_wangke_class qkc "
        + "LEFT JOIN qingka_wangke_fenlei qkf ON qkc.fenlei = qkf.id"
        + whereSql
        + " ORDER BY qkc.sort ASC,qkc.cid ASC LIMIT ?,?";
    return jdbcTemplate.queryForList(sql, args.toArray());
  }
}
