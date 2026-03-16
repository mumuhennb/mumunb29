package com.qingka.minimal.dao;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Repository
public class MenuDao {
    private final JdbcTemplate jdbcTemplate;

    public MenuDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Map<String, Object>> listEnabledMenus() {
        String sql = "select id, pid, name, type, path, component, redirect, auth_code, meta, status, sort from qingka_wangke_menus where status = 1 order by sort asc, id asc";
        return jdbcTemplate.queryForList(sql);
    }

    public Set<Integer> listVisibleMenuIds(List<Integer> roleIds) {
        if (roleIds == null || roleIds.isEmpty()) {
            return Set.of();
        }
        String inSql = roleIds.stream().map(String::valueOf).collect(Collectors.joining(","));
        String sql = "select distinct menu_id from qingka_wangke_role_menu_auth where role_id in (" + inSql + ") and grant_type = 'menu' and auth_mark = 'visible' and status = 1";
        return jdbcTemplate.query(sql, (rs, rowNum) -> rs.getInt("menu_id")).stream().collect(Collectors.toSet());
    }

    public List<Map<String, Object>> listButtonGrants(List<Integer> roleIds) {
        if (roleIds == null || roleIds.isEmpty()) {
            return List.of();
        }
        String inSql = roleIds.stream().map(String::valueOf).collect(Collectors.joining(","));
        String sql = "select menu_id, auth_mark from qingka_wangke_role_menu_auth where role_id in (" + inSql + ") and grant_type = 'button' and status = 1";
        return jdbcTemplate.queryForList(sql);
    }
}
