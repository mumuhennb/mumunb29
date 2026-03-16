package com.qingka.minimal.xtgl.jcpz.wzsz.controller;

import com.qingka.minimal.common.Code;
import com.qingka.minimal.common.Resp;
import com.qingka.minimal.config.AuthGate;
import com.qingka.minimal.security.LoginSes;
import com.qingka.minimal.xtgl.jcpz.wzsz.service.WzszSvc;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController("xtglJcpzWzszCtl")
@RequestMapping({"/api/xtgl/jcpz/wzsz", "/api/system/web-settings", "/api/web-settings", "/system/web-settings"})
public class WzszCtl {
  private final WzszSvc wzszSvc;

  public WzszCtl(WzszSvc wzszSvc) {
    this.wzszSvc = wzszSvc;
  }

  @GetMapping({"", "/", "/get"})
  public Resp<Map<String, String>> get(HttpServletRequest request) {
    try {
      return Resp.success(wzszSvc.getSettings(resolveAdminUid(request)));
    } catch (AuthException ex) {
      return Resp.fail(ex.code, ex.getMessage());
    } catch (RuntimeException ex) {
      return Resp.fail(Code.ERROR, ex.getMessage());
    }
  }

  @PostMapping({"", "/", "/save"})
  public Resp<Boolean> save(@RequestBody(required = false) Map<String, Object> payload, HttpServletRequest request) {
    try {
      wzszSvc.saveSettings(resolveAdminUid(request), payload);
      return Resp.success(true);
    } catch (AuthException ex) {
      return Resp.fail(ex.code, ex.getMessage());
    } catch (IllegalArgumentException ex) {
      return Resp.fail(Code.ERROR, ex.getMessage());
    } catch (RuntimeException ex) {
      return Resp.fail(Code.ERROR, ex.getMessage());
    }
  }

  private Integer resolveAdminUid(HttpServletRequest request) {
    LoginSes session = (LoginSes) request.getAttribute(AuthGate.LOGIN_SESSION_ATTR);
    if (session == null || session.getUserId() == null || session.getUserId() <= 0) {
      throw new AuthException(Code.UNAUTHORIZED, "Unauthorized");
    }
    if (!hasAdminRole(session.getRoles())) {
      throw new AuthException(403, "No permission");
    }
    return session.getUserId();
  }

  private boolean hasAdminRole(List<String> roles) {
    if (roles == null || roles.isEmpty()) {
      return false;
    }
    for (String role : roles) {
      if (role == null) {
        continue;
      }
      String normalized = role.trim().toLowerCase();
      if ("super".equals(normalized)
        || "admin".equals(normalized)
        || "r_super".equals(normalized)
        || "r_admin".equals(normalized)) {
        return true;
      }
    }
    return false;
  }

  private static final class AuthException extends RuntimeException {
    private final int code;

    private AuthException(int code, String message) {
      super(message);
      this.code = code;
    }
  }
}
