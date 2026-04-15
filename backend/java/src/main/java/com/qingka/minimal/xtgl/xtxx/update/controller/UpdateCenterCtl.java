package com.qingka.minimal.xtgl.xtxx.update.controller;

import com.qingka.minimal.common.Code;
import com.qingka.minimal.common.Resp;
import com.qingka.minimal.config.AuthGate;
import com.qingka.minimal.security.LoginSes;
import com.qingka.minimal.xtgl.xtxx.update.service.UpdateCenterSvc;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/xtgl/xtxx/update-center")
public class UpdateCenterCtl {
  private final UpdateCenterSvc updateCenterSvc;

  public UpdateCenterCtl(UpdateCenterSvc updateCenterSvc) {
    this.updateCenterSvc = updateCenterSvc;
  }

  @GetMapping("/info")
  public Resp<Map<String, Object>> info(HttpServletRequest request) {
    try {
      ensureSuper(session(request));
      return Resp.success(updateCenterSvc.info());
    } catch (RuntimeException ex) {
      return Resp.fail(Code.ERROR, ex.getMessage());
    }
  }

  @PostMapping("/check")
  public Resp<Map<String, Object>> check(HttpServletRequest request) {
    try {
      ensureSuper(session(request));
      return Resp.success(updateCenterSvc.checkLatest());
    } catch (RuntimeException ex) {
      return Resp.fail(Code.ERROR, ex.getMessage());
    }
  }

  @PostMapping("/upgrade")
  public Resp<Map<String, Object>> upgrade(HttpServletRequest request) {
    try {
      ensureSuper(session(request));
      return Resp.success(updateCenterSvc.runUpgrade());
    } catch (RuntimeException ex) {
      return Resp.fail(Code.ERROR, ex.getMessage());
    }
  }

  private LoginSes session(HttpServletRequest request) {
    return (LoginSes) request.getAttribute(AuthGate.LOGIN_SESSION_ATTR);
  }

  private void ensureSuper(LoginSes session) {
    if (session == null || session.getUserId() == null || session.getUserId() <= 0) {
      throw new RuntimeException("Unauthorized");
    }
    if (!hasSuperRole(session.getRoles())) {
      throw new RuntimeException("No permission");
    }
  }

  private boolean hasSuperRole(List<String> roleKeys) {
    if (roleKeys == null || roleKeys.isEmpty()) {
      return false;
    }
    for (String roleKey : roleKeys) {
      String normalized = roleKey == null ? "" : roleKey.trim().toUpperCase(Locale.ROOT);
      if ("R_SUPER".equals(normalized) || "SUPER".equals(normalized)) {
        return true;
      }
    }
    return false;
  }
}
