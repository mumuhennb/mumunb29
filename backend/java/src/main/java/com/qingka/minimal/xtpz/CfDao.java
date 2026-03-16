package com.qingka.minimal.xtpz;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

@Repository
public class CfDao {
    private final JdbcTemplate jdbcTemplate;

    public CfDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Map<String, Object>> findAll() {
        String sql = "select v, `k` from qingka_wangke_config order by v asc";
        return jdbcTemplate.queryForList(sql);
    }

    public List<Map<String, Object>> findByKeys(List<String> keys) {
        if (keys == null || keys.isEmpty()) {
            return List.of();
        }
        String placeholders = String.join(",", keys.stream().map(k -> "?").toList());
        String sql = "select v, `k` from qingka_wangke_config where v in (" + placeholders + ")";
        return jdbcTemplate.queryForList(sql, keys.toArray());
    }
}

