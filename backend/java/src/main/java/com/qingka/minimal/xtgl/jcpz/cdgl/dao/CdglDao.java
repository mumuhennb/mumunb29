package com.qingka.minimal.xtgl.jcpz.cdgl.dao;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class CdglDao {
  private final JdbcTemplate jdbcTemplate;

  public CdglDao(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  public List<Map<String, Object>> listMenus(boolean includeDisabled) {
    StringBuilder sql = new StringBuilder()
      .append("SELECT id, pid, name, type, path, component, redirect, auth_code AS authCode, ")
      .append("status, sort, meta, permission_mode AS permissionMode ")
      .append("FROM qingka_wangke_menus ");
    if (!includeDisabled) {
      sql.append("WHERE status = 1 ");
    }
    sql.append("ORDER BY sort ASC, id ASC");
    return jdbcTemplate.queryForList(sql.toString());
  }

  public Map<String, Object> findMenuById(Integer id) {
    List<Map<String, Object>> rows = jdbcTemplate.queryForList(
      "SELECT id, pid, name, type, path, component, redirect, auth_code AS authCode, "
        + "status, sort, meta, permission_mode AS permissionMode "
        + "FROM qingka_wangke_menus WHERE id = ? LIMIT 1",
      id
    );
    if (rows.isEmpty()) {
      return null;
    }
    return rows.get(0);
  }

  public List<Map<String, Object>> listMenuIdsAndPid() {
    return jdbcTemplate.queryForList("SELECT id, pid FROM qingka_wangke_menus");
  }

  public Integer insertMenu(
    Integer pid,
    String name,
    String type,
    String path,
    String component,
    String redirect,
    String authCode,
    Integer status,
    Integer sort,
    String meta,
    String permissionMode
  ) {
    final String sql =
      "INSERT INTO qingka_wangke_menus "
        + "(pid, name, type, path, component, redirect, auth_code, status, sort, meta, permission_mode) "
        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

    KeyHolder keyHolder = new GeneratedKeyHolder();
    jdbcTemplate.update(
      connection -> {
        PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
        ps.setObject(1, pid);
        ps.setObject(2, name);
        ps.setObject(3, type);
        ps.setObject(4, path);
        ps.setObject(5, component);
        ps.setObject(6, redirect);
        ps.setObject(7, authCode);
        ps.setObject(8, status);
        ps.setObject(9, sort);
        ps.setObject(10, meta);
        ps.setObject(11, permissionMode);
        return ps;
      },
      keyHolder
    );

    Number key = keyHolder.getKey();
    return key == null ? null : key.intValue();
  }

  public void updateMenu(
    Integer id,
    Integer pid,
    String name,
    String type,
    String path,
    String component,
    String redirect,
    String authCode,
    Integer status,
    Integer sort,
    String meta,
    String permissionMode
  ) {
    jdbcTemplate.update(
      "UPDATE qingka_wangke_menus "
        + "SET pid = ?, name = ?, type = ?, path = ?, component = ?, redirect = ?, auth_code = ?, "
        + "status = ?, sort = ?, meta = ?, permission_mode = ? "
        + "WHERE id = ?",
      pid,
      name,
      type,
      path,
      component,
      redirect,
      authCode,
      status,
      sort,
      meta,
      permissionMode,
      id
    );
  }

  public void updateMenuMetaAndPermissionMode(Integer id, String meta, String permissionMode) {
    jdbcTemplate.update(
      "UPDATE qingka_wangke_menus SET meta = ?, permission_mode = ? WHERE id = ?",
      meta,
      permissionMode,
      id
    );
  }

  public void deleteRoleMenuAuthByMenuIds(List<Integer> menuIds) {
    if (menuIds == null || menuIds.isEmpty()) {
      return;
    }
    String placeholders = menuIds.stream().map(item -> "?").collect(Collectors.joining(","));
    String sql = "DELETE FROM qingka_wangke_role_menu_auth WHERE menu_id IN (" + placeholders + ")";
    jdbcTemplate.update(sql, menuIds.toArray());
  }

  public void deleteMenusByIds(List<Integer> menuIds) {
    if (menuIds == null || menuIds.isEmpty()) {
      return;
    }
    String placeholders = menuIds.stream().map(item -> "?").collect(Collectors.joining(","));
    String sql = "DELETE FROM qingka_wangke_menus WHERE id IN (" + placeholders + ")";
    jdbcTemplate.update(sql, menuIds.toArray());
  }

  public int countByPidAndPath(Integer pid, String path, Integer excludeId) {
    StringBuilder sql = new StringBuilder("SELECT COUNT(1) FROM qingka_wangke_menus WHERE pid = ? AND path = ?");
    List<Object> args = new ArrayList<>(Arrays.asList(pid, path));
    if (excludeId != null) {
      sql.append(" AND id <> ?");
      args.add(excludeId);
    }
    Integer count = jdbcTemplate.queryForObject(sql.toString(), Integer.class, args.toArray());
    return count == null ? 0 : count;
  }

  public int countByPidAndName(Integer pid, String name, Integer excludeId) {
    StringBuilder sql = new StringBuilder("SELECT COUNT(1) FROM qingka_wangke_menus WHERE pid = ? AND name = ?");
    List<Object> args = new ArrayList<>(Arrays.asList(pid, name));
    if (excludeId != null) {
      sql.append(" AND id <> ?");
      args.add(excludeId);
    }
    Integer count = jdbcTemplate.queryForObject(sql.toString(), Integer.class, args.toArray());
    return count == null ? 0 : count;
  }
}

