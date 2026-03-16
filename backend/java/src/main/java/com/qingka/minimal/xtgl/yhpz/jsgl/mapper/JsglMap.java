package com.qingka.minimal.xtgl.yhpz.jsgl.mapper;

import com.qingka.minimal.xtgl.yhpz.jsgl.dto.JsglGrantReq;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.BatchPreparedStatementSetter;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

@Repository("xtglYhpzJsglMap")
public class JsglMap {
  private final JdbcTemplate jdbcTemplate;

  public JsglMap(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  public List<String> findRoleKeysByUid(Integer uid) {
    String sql =
      "SELECT r.role_key FROM qingka_wangke_role r "
        + "JOIN qingka_wangke_user_role ur ON ur.role_id = r.id "
        + "WHERE ur.uid = ? AND r.status = 1 AND r.enabled = 1";
    return jdbcTemplate.query(sql, (rs, rowNum) -> rs.getString("role_key"), uid);
  }

  public List<Map<String, Object>> listRoles(
    String roleName,
    String roleCode,
    String description,
    Boolean enabled,
    int offset,
    int limit
  ) {
    StringBuilder sql = new StringBuilder()
      .append("SELECT id AS roleId, role_name AS roleName, role_key AS roleCode, ")
      .append("description, enabled, create_time AS createTime ")
      .append("FROM qingka_wangke_role WHERE 1=1");
    List<Object> args = new ArrayList<>();

    if (StringUtils.hasText(roleName)) {
      sql.append(" AND role_name LIKE ?");
      args.add(queryLike(roleName));
    }
    if (StringUtils.hasText(roleCode)) {
      sql.append(" AND role_key LIKE ?");
      args.add(queryLike(roleCode));
    }
    if (StringUtils.hasText(description)) {
      sql.append(" AND description LIKE ?");
      args.add(queryLike(description));
    }
    if (enabled != null) {
      sql.append(" AND enabled = ?");
      args.add(enabled ? 1 : 0);
    }

    sql.append(" ORDER BY id DESC LIMIT ?, ?");
    args.add(Math.max(0, offset));
    args.add(Math.max(1, limit));

    return jdbcTemplate.queryForList(sql.toString(), args.toArray());
  }

  public long countRoles(String roleName, String roleCode, String description, Boolean enabled) {
    StringBuilder sql = new StringBuilder("SELECT COUNT(1) FROM qingka_wangke_role WHERE 1=1");
    List<Object> args = new ArrayList<>();

    if (StringUtils.hasText(roleName)) {
      sql.append(" AND role_name LIKE ?");
      args.add(queryLike(roleName));
    }
    if (StringUtils.hasText(roleCode)) {
      sql.append(" AND role_key LIKE ?");
      args.add(queryLike(roleCode));
    }
    if (StringUtils.hasText(description)) {
      sql.append(" AND description LIKE ?");
      args.add(queryLike(description));
    }
    if (enabled != null) {
      sql.append(" AND enabled = ?");
      args.add(enabled ? 1 : 0);
    }

    Long out = jdbcTemplate.queryForObject(sql.toString(), Long.class, args.toArray());
    return out == null ? 0L : out;
  }

  public Map<String, Object> findRoleById(Integer roleId) {
    List<Map<String, Object>> rows = jdbcTemplate.queryForList(
      "SELECT id AS roleId, role_name AS roleName, role_key AS roleCode, description, enabled, status, create_time AS createTime "
        + "FROM qingka_wangke_role WHERE id = ? LIMIT 1",
      roleId
    );
    return rows.isEmpty() ? null : rows.get(0);
  }

  public long countRoleCode(String roleCode, Integer excludeRoleId) {
    StringBuilder sql = new StringBuilder("SELECT COUNT(1) FROM qingka_wangke_role WHERE role_key = ?");
    List<Object> args = new ArrayList<>();
    args.add(roleCode);

    if (excludeRoleId != null && excludeRoleId > 0) {
      sql.append(" AND id <> ?");
      args.add(excludeRoleId);
    }

    Long out = jdbcTemplate.queryForObject(sql.toString(), Long.class, args.toArray());
    return out == null ? 0L : out;
  }

  public Integer insertRole(String roleName, String roleCode, String description, int enabled) {
    String sql =
      "INSERT INTO qingka_wangke_role "
        + "(role_name, role_key, description, status, enabled, create_time, update_time) "
        + "VALUES (?, ?, ?, ?, ?, NOW(), NOW())";

    KeyHolder keyHolder = new GeneratedKeyHolder();
    jdbcTemplate.update(
      connection -> {
        PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
        ps.setString(1, roleName);
        ps.setString(2, roleCode);
        ps.setString(3, description);
        ps.setInt(4, enabled);
        ps.setInt(5, enabled);
        return ps;
      },
      keyHolder
    );

    Number key = keyHolder.getKey();
    return key == null ? null : key.intValue();
  }

  public int updateRole(Integer roleId, String roleName, String roleCode, String description, int enabled) {
    return jdbcTemplate.update(
      "UPDATE qingka_wangke_role SET role_name = ?, role_key = ?, description = ?, status = ?, enabled = ?, update_time = NOW() WHERE id = ?",
      roleName,
      roleCode,
      description,
      enabled,
      enabled,
      roleId
    );
  }

  public int deleteRoleById(Integer roleId) {
    return jdbcTemplate.update("DELETE FROM qingka_wangke_role WHERE id = ?", roleId);
  }

  public int deleteRoleMenuAuthByRoleId(Integer roleId) {
    return jdbcTemplate.update("DELETE FROM qingka_wangke_role_menu_auth WHERE role_id = ?", roleId);
  }

  public List<Integer> listVisibleMenuIdsByRoleId(Integer roleId) {
    String sql =
      "SELECT DISTINCT menu_id FROM qingka_wangke_role_menu_auth "
        + "WHERE role_id = ? AND grant_type = 'menu' AND auth_mark = 'visible' AND status = 1 "
        + "ORDER BY menu_id ASC";
    return jdbcTemplate.query(sql, (rs, rowNum) -> rs.getInt("menu_id"), roleId);
  }

  public List<Map<String, Object>> listPermissionGrantsByRoleId(Integer roleId) {
    String sql =
      "SELECT menu_id AS menuId, grant_type AS grantType, auth_mark AS authMark "
        + "FROM qingka_wangke_role_menu_auth "
        + "WHERE role_id = ? AND grant_type IN ('button', 'module') AND status = 1 "
        + "ORDER BY menu_id ASC, grant_type ASC, auth_mark ASC";
    return jdbcTemplate.queryForList(sql, roleId);
  }

  public int deleteRoleMenuAuthByGrantTypes(Integer roleId, List<String> grantTypes) {
    if (grantTypes == null || grantTypes.isEmpty()) {
      return deleteRoleMenuAuthByRoleId(roleId);
    }

    String placeholders = grantTypes.stream().map(item -> "?").collect(Collectors.joining(","));
    String sql =
      "DELETE FROM qingka_wangke_role_menu_auth WHERE role_id = ? AND grant_type IN ("
        + placeholders
        + ")";

    List<Object> args = new ArrayList<>();
    args.add(roleId);
    args.addAll(grantTypes);
    return jdbcTemplate.update(sql, args.toArray());
  }

  public void insertVisibleMenuBatch(Integer roleId, List<Integer> menuIds) {
    if (menuIds == null || menuIds.isEmpty()) {
      return;
    }

    String sql =
      "INSERT IGNORE INTO qingka_wangke_role_menu_auth "
        + "(role_id, menu_id, grant_type, auth_mark, status, created_at, updated_at) "
        + "VALUES (?, ?, 'menu', 'visible', 1, NOW(), NOW())";

    jdbcTemplate.batchUpdate(
      sql,
      new BatchPreparedStatementSetter() {
        @Override
        public void setValues(PreparedStatement ps, int i) throws java.sql.SQLException {
          ps.setInt(1, roleId);
          ps.setInt(2, menuIds.get(i));
        }

        @Override
        public int getBatchSize() {
          return menuIds.size();
        }
      }
    );
  }

  public void insertGrantBatch(Integer roleId, List<JsglGrantReq> authList) {
    if (authList == null || authList.isEmpty()) {
      return;
    }

    String sql =
      "INSERT IGNORE INTO qingka_wangke_role_menu_auth "
        + "(role_id, menu_id, grant_type, auth_mark, status, created_at, updated_at) "
        + "VALUES (?, ?, ?, ?, 1, NOW(), NOW())";

    jdbcTemplate.batchUpdate(
      sql,
      new BatchPreparedStatementSetter() {
        @Override
        public void setValues(PreparedStatement ps, int i) throws java.sql.SQLException {
          JsglGrantReq item = authList.get(i);
          ps.setInt(1, roleId);
          ps.setInt(2, item.getMenuId());
          ps.setString(3, item.getGrantType());
          ps.setString(4, item.getAuthMark());
        }

        @Override
        public int getBatchSize() {
          return authList.size();
        }
      }
    );
  }

  public List<Integer> listRoleUserIds(Integer roleId) {
    return jdbcTemplate.query(
      "SELECT uid FROM qingka_wangke_user_role WHERE role_id = ? ORDER BY uid ASC",
      (rs, rowNum) -> rs.getInt("uid"),
      roleId
    );
  }

  public int deleteRoleUsersByRoleId(Integer roleId) {
    return jdbcTemplate.update("DELETE FROM qingka_wangke_user_role WHERE role_id = ?", roleId);
  }

  public void insertRoleUsersBatch(Integer roleId, List<Integer> userIds) {
    if (userIds == null || userIds.isEmpty()) {
      return;
    }

    String sql = "INSERT IGNORE INTO qingka_wangke_user_role(uid, role_id) VALUES (?, ?)";
    jdbcTemplate.batchUpdate(
      sql,
      new BatchPreparedStatementSetter() {
        @Override
        public void setValues(PreparedStatement ps, int i) throws java.sql.SQLException {
          ps.setInt(1, userIds.get(i));
          ps.setInt(2, roleId);
        }

        @Override
        public int getBatchSize() {
          return userIds.size();
        }
      }
    );
  }

  public List<Map<String, Object>> listUsers(String keyword, int offset, int limit) {
    StringBuilder sql = new StringBuilder()
      .append("SELECT uid, user, COALESCE(name, '') AS name ")
      .append("FROM qingka_wangke_user WHERE 1=1");
    List<Object> args = new ArrayList<>();

    if (StringUtils.hasText(keyword)) {
      sql.append(" AND (CAST(uid AS CHAR) LIKE ? OR user LIKE ? OR name LIKE ?)");
      String like = queryLike(keyword);
      args.add(like);
      args.add(like);
      args.add(like);
    }

    sql.append(" ORDER BY uid DESC LIMIT ?, ?");
    args.add(Math.max(0, offset));
    args.add(Math.max(1, limit));

    return jdbcTemplate.queryForList(sql.toString(), args.toArray());
  }

  public long countUsers(String keyword) {
    StringBuilder sql = new StringBuilder("SELECT COUNT(1) FROM qingka_wangke_user WHERE 1=1");
    List<Object> args = new ArrayList<>();

    if (StringUtils.hasText(keyword)) {
      sql.append(" AND (CAST(uid AS CHAR) LIKE ? OR user LIKE ? OR name LIKE ?)");
      String like = queryLike(keyword);
      args.add(like);
      args.add(like);
      args.add(like);
    }

    Long out = jdbcTemplate.queryForObject(sql.toString(), Long.class, args.toArray());
    return out == null ? 0L : out;
  }

  private String queryLike(String val) {
    return "%" + val.trim() + "%";
  }
}
