package com.qingka.minimal.xtgl.yhpz.jsgl.service;

import com.qingka.minimal.xtgl.yhpz.jsgl.dto.JsglPermissionSaveReq;
import com.qingka.minimal.xtgl.yhpz.jsgl.dto.JsglRoleSaveReq;
import java.util.List;
import java.util.Map;

public interface JsglSvc {
  Map<String, Object> listRoles(
    Integer uid,
    int current,
    int size,
    String roleName,
    String roleCode,
    String description,
    Boolean enabled
  );

  Integer createRole(Integer uid, JsglRoleSaveReq request);

  void updateRole(Integer uid, Integer roleId, JsglRoleSaveReq request);

  void deleteRole(Integer uid, Integer roleId);

  List<Map<String, Object>> listMenus(Integer uid);

  Map<String, Object> getRolePermissions(Integer uid, Integer roleId);

  void saveRolePermissions(Integer uid, Integer roleId, JsglPermissionSaveReq request);

  Map<String, Object> getRoleUsers(Integer uid, Integer roleId);

  void saveRoleUsers(Integer uid, Integer roleId, List<Integer> userIds);

  Map<String, Object> listUsers(Integer uid, int current, int size, String keyword);
}
