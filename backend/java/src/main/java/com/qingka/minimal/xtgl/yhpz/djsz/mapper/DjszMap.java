package com.qingka.minimal.xtgl.yhpz.djsz.mapper;

import com.qingka.minimal.xtgl.yhpz.djsz.entity.DjszEnt;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

@Repository("xtglYhpzDjszMap")
public class DjszMap {
  private final JdbcTemplate jdbcTemplate;

  public DjszMap(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  public List<DjszEnt> listPage(String keyword, String enabledFlag, int offset, int size) {
    StringBuilder sql = new StringBuilder()
      .append("SELECT id, sort, name, rate, money, addkf, gjkf, status, time, `czAuth` ")
      .append("FROM qingka_wangke_dengji WHERE 1=1");
    List<Object> args = new ArrayList<>();

    if (StringUtils.hasText(keyword)) {
      sql.append(" AND name LIKE ?");
      args.add(queryLike(keyword));
    }
    if (StringUtils.hasText(enabledFlag)) {
      sql.append(" AND status = ?");
      args.add(enabledFlag);
    }

    sql.append(" ORDER BY sort ASC, rate ASC, id ASC LIMIT ?, ?");
    args.add(Math.max(0, offset));
    args.add(Math.max(1, size));

    return jdbcTemplate.query(sql.toString(), (rs, rowNum) -> toEnt(rs), args.toArray());
  }

  public long countPage(String keyword, String enabledFlag) {
    StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM qingka_wangke_dengji WHERE 1=1");
    List<Object> args = new ArrayList<>();

    if (StringUtils.hasText(keyword)) {
      sql.append(" AND name LIKE ?");
      args.add(queryLike(keyword));
    }
    if (StringUtils.hasText(enabledFlag)) {
      sql.append(" AND status = ?");
      args.add(enabledFlag);
    }

    Long out = jdbcTemplate.queryForObject(sql.toString(), Long.class, args.toArray());
    return out == null ? 0L : out;
  }

  public DjszEnt byId(Integer id) {
    String sql =
      "SELECT id, sort, name, rate, money, addkf, gjkf, status, time, `czAuth` "
        + "FROM qingka_wangke_dengji WHERE id = ? LIMIT 1";
    List<DjszEnt> rows = jdbcTemplate.query(sql, (rs, rowNum) -> toEnt(rs), id);
    return rows.isEmpty() ? null : rows.get(0);
  }

  public Integer insert(DjszEnt ent) {
    String sql =
      "INSERT INTO qingka_wangke_dengji(sort, name, rate, money, addkf, gjkf, status, time, `czAuth`) "
        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";

    KeyHolder keyHolder = new GeneratedKeyHolder();
    jdbcTemplate.update(
      conn -> {
        PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
        ps.setInt(1, safeInt(ent.getSort(), 0));
        ps.setString(2, txt(ent.getName()));
        ps.setBigDecimal(3, ent.getRate());
        ps.setBigDecimal(4, ent.getMoney());
        ps.setString(5, txt(ent.getAddkf()));
        ps.setString(6, txt(ent.getGjkf()));
        ps.setString(7, txt(ent.getStatus()));
        ps.setString(8, txt(ent.getTime()));
        ps.setString(9, txt(ent.getCzAuth()));
        return ps;
      },
      keyHolder
    );

    Number key = keyHolder.getKey();
    return key == null ? null : key.intValue();
  }

  public int updateById(DjszEnt ent) {
    String sql =
      "UPDATE qingka_wangke_dengji "
        + "SET sort = ?, name = ?, rate = ?, money = ?, addkf = ?, gjkf = ?, status = ?, `czAuth` = ? "
        + "WHERE id = ? LIMIT 1";
    return jdbcTemplate.update(
      sql,
      safeInt(ent.getSort(), 0),
      txt(ent.getName()),
      ent.getRate(),
      ent.getMoney(),
      txt(ent.getAddkf()),
      txt(ent.getGjkf()),
      txt(ent.getStatus()),
      txt(ent.getCzAuth()),
      ent.getId()
    );
  }

  public int deleteById(Integer id) {
    return jdbcTemplate.update("DELETE FROM qingka_wangke_dengji WHERE id = ? LIMIT 1", id);
  }

  public boolean hasSuperRole(Integer uid) {
    if (uid == null || uid <= 0) {
      return false;
    }
    try {
      Long count = jdbcTemplate.queryForObject(
        """
        SELECT COUNT(*)
        FROM qingka_wangke_user_role ur
        INNER JOIN qingka_wangke_role r ON r.id = ur.role_id
        WHERE ur.uid = ?
          AND r.status = 1
          AND r.enabled = 1
          AND UPPER(TRIM(IFNULL(r.role_key, ''))) IN ('R_SUPER', 'SUPER')
        """,
        Long.class,
        uid
      );
      return count != null && count > 0L;
    } catch (Exception ignore) {
      return false;
    }
  }

  private DjszEnt toEnt(java.sql.ResultSet rs) throws java.sql.SQLException {
    DjszEnt ent = new DjszEnt();
    ent.setId(rs.getInt("id"));
    ent.setSort(toInt(rs.getObject("sort")));
    ent.setName(txt(rs.getString("name")));
    ent.setRate(rs.getBigDecimal("rate"));
    ent.setMoney(rs.getBigDecimal("money"));
    ent.setAddkf(txt(rs.getString("addkf")));
    ent.setGjkf(txt(rs.getString("gjkf")));
    ent.setStatus(txt(rs.getString("status")));
    ent.setTime(txt(rs.getString("time")));
    ent.setCzAuth(txt(rs.getString("czAuth")));
    return ent;
  }

  private String queryLike(String val) {
    return "%" + val.trim() + "%";
  }

  private int safeInt(Integer val, int dft) {
    return val == null ? dft : val;
  }

  private int toInt(Object val) {
    if (val == null) {
      return 0;
    }
    if (val instanceof Number numberVal) {
      return numberVal.intValue();
    }
    try {
      return Integer.parseInt(String.valueOf(val).trim());
    } catch (Exception ignore) {
      return 0;
    }
  }

  private String txt(String val) {
    return val == null ? "" : val.trim();
  }
}
