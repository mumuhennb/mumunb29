package com.qingka.minimal.xtgl.yhpz.jsgl.controller;

import com.qingka.minimal.common.Code;
import com.qingka.minimal.common.Resp;
import com.qingka.minimal.config.AuthGate;
import com.qingka.minimal.security.LoginSes;
import com.qingka.minimal.xtgl.yhpz.jsgl.dto.JsglPermissionSaveReq;
import com.qingka.minimal.xtgl.yhpz.jsgl.dto.JsglRoleSaveReq;
import com.qingka.minimal.xtgl.yhpz.jsgl.dto.JsglUsersSaveReq;
import com.qingka.minimal.xtgl.yhpz.jsgl.exception.JsglBizEx;
import com.qingka.minimal.xtgl.yhpz.jsgl.service.JsglSvc;
import jakarta.servlet.http.HttpServletRequest;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController("xtglYhpzJsglCtl")
@RequestMapping("/api/xtgl/yhpz/jsgl")
public class JsglCtl {
  private final JsglSvc jsglSvc;

  public JsglCtl(JsglSvc jsglSvc) {
    this.jsglSvc = jsglSvc;
  }

  @GetMapping("/lb")
  public Resp<Map<String, Object>> lb(
    @RequestParam(value = "current", required = false, defaultValue = "1") Integer current,
    @RequestParam(value = "size", required = false, defaultValue = "20") Integer size,
    @RequestParam(value = "roleName", required = false) String roleName,
    @RequestParam(value = "roleCode", required = false) String roleCode,
    @RequestParam(value = "description", required = false) String description,
    @RequestParam(value = "enabled", required = false) Boolean enabled,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(jsglSvc.listRoles(uid(request), current, size, roleName, roleCode, description, enabled));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/xz")
  public Resp<Map<String, Object>> xz(@RequestBody(required = false) JsglRoleSaveReq req, HttpServletRequest request) {
    try {
      Integer roleId = jsglSvc.createRole(uid(request), req);
      Map<String, Object> data = new LinkedHashMap<>();
      data.put("id", roleId);
      return Resp.success(data);
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/xg/{id}")
  public Resp<Boolean> xg(
    @PathVariable("id") Integer id,
    @RequestBody(required = false) JsglRoleSaveReq req,
    HttpServletRequest request
  ) {
    try {
      jsglSvc.updateRole(uid(request), id, req);
      return Resp.success(true);
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/sc/{id}")
  public Resp<Boolean> sc(@PathVariable("id") Integer id, HttpServletRequest request) {
    try {
      jsglSvc.deleteRole(uid(request), id);
      return Resp.success(true);
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/cd")
  public Resp<List<Map<String, Object>>> cd(HttpServletRequest request) {
    try {
      return Resp.success(jsglSvc.listMenus(uid(request)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/qx/{roleId}")
  public Resp<Map<String, Object>> qx(@PathVariable("roleId") Integer roleId, HttpServletRequest request) {
    try {
      return Resp.success(jsglSvc.getRolePermissions(uid(request), roleId));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/qx/{roleId}")
  public Resp<Boolean> saveQx(
    @PathVariable("roleId") Integer roleId,
    @RequestBody(required = false) JsglPermissionSaveReq req,
    HttpServletRequest request
  ) {
    try {
      jsglSvc.saveRolePermissions(uid(request), roleId, req);
      return Resp.success(true);
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/cy/{roleId}")
  public Resp<Map<String, Object>> cy(@PathVariable("roleId") Integer roleId, HttpServletRequest request) {
    try {
      return Resp.success(jsglSvc.getRoleUsers(uid(request), roleId));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/cy/{roleId}")
  public Resp<Boolean> saveCy(
    @PathVariable("roleId") Integer roleId,
    @RequestBody(required = false) JsglUsersSaveReq req,
    HttpServletRequest request
  ) {
    try {
      jsglSvc.saveRoleUsers(uid(request), roleId, req == null ? null : req.getUserIds());
      return Resp.success(true);
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/yh")
  public Resp<Map<String, Object>> yh(
    @RequestParam(value = "current", required = false, defaultValue = "1") Integer current,
    @RequestParam(value = "size", required = false, defaultValue = "20") Integer size,
    @RequestParam(value = "keyword", required = false) String keyword,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(jsglSvc.listUsers(uid(request), current, size, keyword));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  private Integer uid(HttpServletRequest request) {
    LoginSes ses = (LoginSes) request.getAttribute(AuthGate.LOGIN_SESSION_ATTR);
    return ses == null ? null : ses.getUserId();
  }

  private <T> Resp<T> fail(RuntimeException ex) {
    if (ex instanceof JsglBizEx bizEx) {
      return Resp.fail(bizEx.getCode(), bizEx.getMessage());
    }
    return Resp.fail(Code.ERROR, ex.getMessage());
  }
}
