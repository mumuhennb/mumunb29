package com.qingka.minimal.ybp.ssgg.mapper;

import com.qingka.minimal.ybp.ssgg.entity.SsggEnt;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

@Repository("ybpSsggMap")
public class SsggMap {
    private static final String SORT_EXPR = "CAST(COALESCE(NULLIF(sort, ''), '0') AS SIGNED)";
    private final JdbcTemplate jdbcTemplate;

    public SsggMap(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public int appendReadUid(Integer uid) {
        String sql = "UPDATE qingka_wangke_homenotice "
                + "SET readUIDS = CONCAT(IFNULL(readUIDS, ''), ?, ',') "
                + "WHERE CONCAT(',', IFNULL(readUIDS, '')) NOT LIKE CONCAT('%,', ?, ',%')";
        return jdbcTemplate.update(sql, uid, uid);
    }

    public List<SsggEnt> listLatest(int limit) {
        String sql = "SELECT id, sort, status, title, content, author, top, addtime, uptime, readUIDS "
                + "FROM qingka_wangke_homenotice "
                + "WHERE IFNULL(status, '0') != '0' "
                + "ORDER BY " + SORT_EXPR + " DESC, id DESC LIMIT ?";
        return jdbcTemplate.query(sql, (rs, rowNum) -> toEnt(rs), Math.max(1, limit));
    }

    public List<SsggEnt> listPage(int offset, int size, boolean onlyVisible) {
        StringBuilder sql = new StringBuilder();
        List<Object> args = new ArrayList<>();
        sql.append("SELECT id, sort, status, title, content, author, top, addtime, uptime, readUIDS ")
                .append("FROM qingka_wangke_homenotice ");
        if (onlyVisible) {
            sql.append("WHERE IFNULL(status, '0') != '0' ");
        }
        sql.append("ORDER BY ").append(SORT_EXPR).append(" DESC, id DESC LIMIT ?, ?");
        args.add(Math.max(0, offset));
        args.add(Math.max(1, size));
        return jdbcTemplate.query(sql.toString(), (rs, rowNum) -> toEnt(rs), args.toArray());
    }

    public long countList(boolean onlyVisible) {
        String sql = "SELECT COUNT(*) FROM qingka_wangke_homenotice";
        if (!onlyVisible) {
            Long out = jdbcTemplate.queryForObject(sql, Long.class);
            return out == null ? 0L : out;
        }
        Long out = jdbcTemplate.queryForObject(sql + " WHERE IFNULL(status, '0') != '0'", Long.class);
        return out == null ? 0L : out;
    }

    public Integer maxId() {
        Integer out = jdbcTemplate.queryForObject("SELECT COALESCE(MAX(id), 0) FROM qingka_wangke_homenotice", Integer.class);
        return out == null ? 0 : out;
    }

    public SsggEnt byId(Integer id) {
        String sql = "SELECT id, sort, status, title, content, author, top, addtime, uptime, readUIDS "
                + "FROM qingka_wangke_homenotice WHERE id = ? LIMIT 1";
        List<SsggEnt> rows = jdbcTemplate.query(sql, (rs, rowNum) -> toEnt(rs), id);
        return rows.isEmpty() ? null : rows.get(0);
    }

    public List<SsggEnt> listForSort() {
        String sql = "SELECT id, sort, status, title, content, author, top, addtime, uptime, readUIDS "
                + "FROM qingka_wangke_homenotice ORDER BY " + SORT_EXPR + " DESC, id DESC";
        return jdbcTemplate.query(sql, (rs, rowNum) -> toEnt(rs));
    }

    public int updateSortById(Integer id, String sortValue) {
        String sql = "UPDATE qingka_wangke_homenotice SET sort = ? WHERE id = ? LIMIT 1";
        return jdbcTemplate.update(sql, sortValue, id);
    }

    public Integer insert(SsggEnt ent) {
        String sql = "INSERT INTO qingka_wangke_homenotice "
                + "(sort, title, content, author, status, top, addtime, readUIDS) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(conn -> {
            PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, txt(ent.getSort()));
            ps.setString(2, txt(ent.getTitle()));
            ps.setString(3, txt(ent.getContent()));
            ps.setString(4, txt(ent.getAuthor()));
            ps.setString(5, txt(ent.getStatus()));
            ps.setString(6, txt(ent.getTop()));
            ps.setString(7, txt(ent.getAddtime()));
            ps.setString(8, txt(ent.getReadUIDS()));
            return ps;
        }, keyHolder);
        Number key = keyHolder.getKey();
        return key == null ? null : key.intValue();
    }

    public int updateById(SsggEnt ent) {
        String sql = "UPDATE qingka_wangke_homenotice "
                + "SET title = ?, content = ?, author = ?, status = ?, top = ?, uptime = ? "
                + "WHERE id = ?";
        return jdbcTemplate.update(
                sql,
                txt(ent.getTitle()),
                txt(ent.getContent()),
                txt(ent.getAuthor()),
                txt(ent.getStatus()),
                txt(ent.getTop()),
                txt(ent.getUptime()),
                ent.getId()
        );
    }

    public int deleteByIds(List<Integer> ids) {
        if (ids == null || ids.isEmpty()) {
            return 0;
        }
        StringBuilder sql = new StringBuilder("DELETE FROM qingka_wangke_homenotice WHERE id IN (");
        for (int i = 0; i < ids.size(); i++) {
            if (i > 0) {
                sql.append(',');
            }
            sql.append('?');
        }
        sql.append(')');
        return jdbcTemplate.update(sql.toString(), ids.toArray());
    }

    private SsggEnt toEnt(java.sql.ResultSet rs) throws java.sql.SQLException {
        SsggEnt ent = new SsggEnt();
        ent.setId(rs.getInt("id"));
        ent.setSort(txt(rs.getString("sort")));
        ent.setStatus(txt(rs.getString("status")));
        ent.setTitle(txt(rs.getString("title")));
        ent.setContent(txt(rs.getString("content")));
        ent.setAuthor(txt(rs.getString("author")));
        ent.setTop(txt(rs.getString("top")));
        ent.setAddtime(txt(rs.getString("addtime")));
        ent.setUptime(txt(rs.getString("uptime")));
        ent.setReadUIDS(txt(rs.getString("readUIDS")));
        return ent;
    }

    private String txt(String val) {
        return val == null ? "" : val.trim();
    }
}
