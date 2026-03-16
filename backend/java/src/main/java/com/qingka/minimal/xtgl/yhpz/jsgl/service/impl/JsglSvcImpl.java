package com.qingka.minimal.xtgl.yhpz.jsgl.service.impl;

import com.qingka.minimal.common.Code;
import com.qingka.minimal.xtgl.jcpz.cdgl.service.CdglSvc;
import com.qingka.minimal.xtgl.yhpz.jsgl.dto.JsglGrantReq;
import com.qingka.minimal.xtgl.yhpz.jsgl.dto.JsglPermissionSaveReq;
import com.qingka.minimal.xtgl.yhpz.jsgl.dto.JsglRoleSaveReq;
import com.qingka.minimal.xtgl.yhpz.jsgl.exception.JsglBizEx;
import com.qingka.minimal.xtgl.yhpz.jsgl.mapper.JsglMap;
import com.qingka.minimal.xtgl.yhpz.jsgl.service.JsglSvc;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("xtglYhpzJsglSvc")
public class JsglSvcImpl implements JsglSvc {
  private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
  private static final List<String> MENU_PERMISSION_GRANT_TYPES = List.of("menu", "button", "module");
  private static final Set<String> SUPER_ROLE_KEYS = Set.of("r_super", "super");
  private static final Set<String> ADMIN_ROLE_KEYS = Set.of("r_super", "super", "r_admin", "admin");

  private final JsglMap jsglMap;
  private final CdglSvc cdglSvc;

  public JsglSvcImpl(JsglMap jsglMap, CdglSvc cdglSvc) {
    this.jsglMap = jsglMap;
    this.cdglSvc = cdglSvc;
  }

  @Override
  public Map<String, Object> listRoles(
    Integer uid,
    int current,
    int size,
    String roleName,
    String roleCode,
    String description,
    Boolean enabled
  ) {
    ensureAdmin(uid);

    int pageCurrent = Math.max(1, current);
    int pageSize = Math.min(Math.max(1, size), 200);
    int offset = (pageCurrent - 1) * pageSize;

    List<Map<String, Object>> rows = jsglMap.listRoles(roleName, roleCode, description, enabled, offset, pageSize);
    long total = jsglMap.countRoles(roleName, roleCode, description, enabled);

    List<Map<String, Object>> records = new ArrayList<>();
    for (Map<String, Object> row : rows) {
      records.add(toRoleItem(row));
    }

    Map<String, Object> pageData = new LinkedHashMap<>();
    pageData.put("records", records);
    pageData.put("total", total);
    pageData.put("current", pageCurrent);
    pageData.put("size", pageSize);
    return pageData;
  }

  @Override
  @Transactional
  public Integer createRole(Integer uid, JsglRoleSaveReq request) {
    ensureAdmin(uid);

    JsglRoleSaveReq req = request == null ? new JsglRoleSaveReq() : request;
    String roleName = trimToNull(req.getRoleName());
    String roleCode = trimToNull(req.getRoleCode());
    if (roleName == null) {
      throw new JsglBizEx(Code.ERROR, "roleName is required");
    }
    if (roleCode == null) {
      throw new JsglBizEx(Code.ERROR, "roleCode is required");
    }

    if (jsglMap.countRoleCode(roleCode, null) > 0) {
      throw new JsglBizEx(Code.ERROR, "roleCode already exists");
    }

    int enabled = req.getEnabled() == null || req.getEnabled() ? 1 : 0;
    Integer roleId = jsglMap.insertRole(roleName, roleCode, defaultString(req.getDescription()), enabled);
    if (roleId == null || roleId <= 0) {
      throw new JsglBizEx(Code.ERROR, "create role failed");
    }
    return roleId;
  }

  @Override
  @Transactional
  public void updateRole(Integer uid, Integer roleId, JsglRoleSaveReq request) {
    ensureAdmin(uid);
    ensureRoleExists(roleId);

    JsglRoleSaveReq req = request == null ? new JsglRoleSaveReq() : request;
    String roleName = trimToNull(req.getRoleName());
    String roleCode = trimToNull(req.getRoleCode());
    if (roleName == null) {
      throw new JsglBizEx(Code.ERROR, "roleName is required");
    }
    if (roleCode == null) {
      throw new JsglBizEx(Code.ERROR, "roleCode is required");
    }

    if (jsglMap.countRoleCode(roleCode, roleId) > 0) {
      throw new JsglBizEx(Code.ERROR, "roleCode already exists");
    }

    int enabled = req.getEnabled() == null || req.getEnabled() ? 1 : 0;
    int affect = jsglMap.updateRole(roleId, roleName, roleCode, defaultString(req.getDescription()), enabled);
    if (affect <= 0) {
      throw new JsglBizEx(Code.ERROR, "update role failed");
    }
  }

  @Override
  @Transactional
  public void deleteRole(Integer uid, Integer roleId) {
    ensureAdmin(uid);
    Map<String, Object> role = ensureRoleExists(roleId);

    String roleCode = defaultString(role.get("roleCode"));
    if (isSuperRole(roleCode)) {
      throw new JsglBizEx(Code.ERROR, "R_SUPER role cannot be deleted");
    }

    jsglMap.deleteRoleMenuAuthByRoleId(roleId);
    jsglMap.deleteRoleUsersByRoleId(roleId);

    int affect = jsglMap.deleteRoleById(roleId);
    if (affect <= 0) {
      throw new JsglBizEx(Code.ERROR, "delete role failed");
    }
  }

  @Override
  public List<Map<String, Object>> listMenus(Integer uid) {
    ensureAdmin(uid);
    List<Map<String, Object>> menuTree = cdglSvc.listMenuTree(true);
    return menuTree == null ? new ArrayList<>() : menuTree;
  }

  @Override
  public Map<String, Object> getRolePermissions(Integer uid, Integer roleId) {
    ensureAdmin(uid);
    ensureRoleExists(roleId);

    List<Integer> menuIds = jsglMap.listVisibleMenuIdsByRoleId(roleId);
    List<Map<String, Object>> authRows = jsglMap.listPermissionGrantsByRoleId(roleId);

    List<Map<String, Object>> authList = new ArrayList<>();
    for (Map<String, Object> row : authRows) {
      Map<String, Object> item = new LinkedHashMap<>();
      item.put("menuId", toInt(row.get("menuId")));
      item.put("grantType", defaultString(row.get("grantType")));
      item.put("authMark", defaultString(row.get("authMark")));
      authList.add(item);
    }

    Map<String, Object> data = new LinkedHashMap<>();
    data.put("menuIds", menuIds == null ? new ArrayList<>() : menuIds);
    data.put("authList", authList);
    return data;
  }

  @Override
  @Transactional
  public void saveRolePermissions(Integer uid, Integer roleId, JsglPermissionSaveReq request) {
    ensureAdmin(uid);
    ensureRoleExists(roleId);

    JsglPermissionSaveReq req = request == null ? new JsglPermissionSaveReq() : request;
    Set<Integer> menuIdSet = new LinkedHashSet<>();

    if (req.getMenuIds() != null) {
      for (Integer menuId : req.getMenuIds()) {
        if (menuId != null && menuId > 0) {
          menuIdSet.add(menuId);
        }
      }
    }

    List<JsglGrantReq> grantList = new ArrayList<>();
    Set<String> grantKeys = new LinkedHashSet<>();
    if (req.getAuthList() != null) {
      for (JsglGrantReq item : req.getAuthList()) {
        if (item == null || item.getMenuId() == null || item.getMenuId() <= 0) {
          continue;
        }

        String grantType = normalizeGrantType(item.getGrantType());
        if (grantType == null) {
          continue;
        }

        String authMark = trimToNull(item.getAuthMark());
        if (authMark == null || "visible".equalsIgnoreCase(authMark)) {
          continue;
        }

        int menuId = item.getMenuId();
        menuIdSet.add(menuId);

        String dedupKey = menuId + ":" + grantType + ":" + authMark.toLowerCase(Locale.ROOT);
        if (!grantKeys.add(dedupKey)) {
          continue;
        }

        JsglGrantReq grant = new JsglGrantReq();
        grant.setMenuId(menuId);
        grant.setGrantType(grantType);
        grant.setAuthMark(authMark);
        grantList.add(grant);
      }
    }

    jsglMap.deleteRoleMenuAuthByGrantTypes(roleId, MENU_PERMISSION_GRANT_TYPES);

    if (!menuIdSet.isEmpty()) {
      jsglMap.insertVisibleMenuBatch(roleId, new ArrayList<>(menuIdSet));
    }
    if (!grantList.isEmpty()) {
      jsglMap.insertGrantBatch(roleId, grantList);
    }
  }

  @Override
  public Map<String, Object> getRoleUsers(Integer uid, Integer roleId) {
    ensureAdmin(uid);
    ensureRoleExists(roleId);

    List<Integer> userIds = jsglMap.listRoleUserIds(roleId);
    Map<String, Object> data = new LinkedHashMap<>();
    data.put("userIds", userIds == null ? new ArrayList<>() : userIds);
    return data;
  }

  @Override
  @Transactional
  public void saveRoleUsers(Integer uid, Integer roleId, List<Integer> userIds) {
    ensureAdmin(uid);

    Map<String, Object> role = ensureRoleExists(roleId);
    String roleCode = defaultString(role.get("roleCode"));

    Set<Integer> validUserIds = new LinkedHashSet<>();
    if (userIds != null) {
      for (Integer userId : userIds) {
        if (userId != null && userId > 0) {
          validUserIds.add(userId);
        }
      }
    }

    if (isSuperRole(roleCode) && validUserIds.isEmpty()) {
      throw new JsglBizEx(Code.ERROR, "R_SUPER role must keep at least one user");
    }

    jsglMap.deleteRoleUsersByRoleId(roleId);
    if (!validUserIds.isEmpty()) {
      jsglMap.insertRoleUsersBatch(roleId, new ArrayList<>(validUserIds));
    }
  }

  @Override
  public Map<String, Object> listUsers(Integer uid, int current, int size, String keyword) {
    ensureAdmin(uid);

    int pageCurrent = Math.max(1, current);
    int pageSize = Math.min(Math.max(1, size), 500);
    int offset = (pageCurrent - 1) * pageSize;

    List<Map<String, Object>> rows = jsglMap.listUsers(keyword, offset, pageSize);
    long total = jsglMap.countUsers(keyword);

    List<Map<String, Object>> records = new ArrayList<>();
    for (Map<String, Object> row : rows) {
      Map<String, Object> item = new LinkedHashMap<>();
      item.put("uid", toInt(row.get("uid")));
      item.put("user", defaultString(row.get("user")));
      String name = defaultString(row.get("name"));
      item.put("name", name.isBlank() ? defaultString(row.get("user")) : name);
      records.add(item);
    }

    Map<String, Object> pageData = new LinkedHashMap<>();
    pageData.put("records", records);
    pageData.put("total", total);
    pageData.put("current", pageCurrent);
    pageData.put("size", pageSize);
    return pageData;
  }

  private void ensureAdmin(Integer uid) {
    if (uid == null || uid <= 0) {
      throw new JsglBizEx(Code.UNAUTHORIZED, "unauthorized");
    }

    if (Integer.valueOf(1).equals(uid)) {
      return;
    }

    List<String> roleKeys = jsglMap.findRoleKeysByUid(uid);
    if (roleKeys != null) {
      for (String roleKey : roleKeys) {
        String normalized = normalizeRoleKey(roleKey);
        if (ADMIN_ROLE_KEYS.contains(normalized)) {
          return;
        }
      }
    }

    throw new JsglBizEx(Code.ERROR, "No permission");
  }

  private Map<String, Object> ensureRoleExists(Integer roleId) {
    if (roleId == null || roleId <= 0) {
      throw new JsglBizEx(Code.ERROR, "invalid roleId");
    }

    Map<String, Object> role = jsglMap.findRoleById(roleId);
    if (role == null) {
      throw new JsglBizEx(404, "role not found");
    }
    return role;
  }

  private Map<String, Object> toRoleItem(Map<String, Object> row) {
    Map<String, Object> item = new LinkedHashMap<>();
    item.put("roleId", toInt(row.get("roleId")));
    item.put("roleName", defaultString(row.get("roleName")));
    item.put("roleCode", defaultString(row.get("roleCode")));
    item.put("description", defaultString(row.get("description")));
    item.put("enabled", toBool(row.get("enabled")));
    item.put("createTime", formatDateTime(row.get("createTime")));
    return item;
  }

  private String normalizeRoleKey(String roleKey) {
    String key = trimToNull(roleKey);
    return key == null ? "" : key.toLowerCase(Locale.ROOT);
  }

  private boolean isSuperRole(String roleKey) {
    return SUPER_ROLE_KEYS.contains(normalizeRoleKey(roleKey));
  }

  private String normalizeGrantType(String grantType) {
    String value = trimToNull(grantType);
    if (value == null) {
      return "button";
    }
    String normalized = value.toLowerCase(Locale.ROOT);
    if ("button".equals(normalized) || "module".equals(normalized)) {
      return normalized;
    }
    return null;
  }

  private String trimToNull(String value) {
    if (value == null) {
      return null;
    }
    String out = value.trim();
    return out.isEmpty() ? null : out;
  }

  private String defaultString(Object value) {
    return value == null ? "" : String.valueOf(value).trim();
  }

  private int toInt(Object value) {
    if (value == null) {
      return 0;
    }
    if (value instanceof Number number) {
      return number.intValue();
    }
    try {
      return Integer.parseInt(String.valueOf(value).trim());
    } catch (Exception ignore) {
      return 0;
    }
  }

  private boolean toBool(Object value) {
    if (value == null) {
      return false;
    }
    if (value instanceof Boolean boolVal) {
      return boolVal;
    }
    String text = String.valueOf(value).trim();
    return "1".equals(text) || "true".equalsIgnoreCase(text);
  }

  private String formatDateTime(Object value) {
    if (value == null) {
      return "";
    }
    if (value instanceof LocalDateTime dateTime) {
      return dateTime.format(DATE_TIME_FORMATTER);
    }
    if (value instanceof Timestamp timestamp) {
      return timestamp.toLocalDateTime().format(DATE_TIME_FORMATTER);
    }
    return String.valueOf(value);
  }
}
