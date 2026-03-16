package com.qingka.minimal.xtgl.xtxx.btzy.controller;

import com.qingka.minimal.common.Code;
import com.qingka.minimal.common.Resp;
import com.qingka.minimal.config.AuthGate;
import com.qingka.minimal.security.LoginSes;
import com.qingka.minimal.xtgl.xtxx.btzy.exception.BtzyBizEx;
import com.qingka.minimal.xtgl.xtxx.btzy.service.BtzySvc;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController("xtglXtxxBtzyCtl")
@RequestMapping("/api/xtgl/xtxx/btzy")
public class BtzyCtl {
  private final BtzySvc btzySvc;

  public BtzyCtl(@Qualifier("xtglXtxxBtzySvc") BtzySvc btzySvc) {
    this.btzySvc = btzySvc;
  }

  @GetMapping("/stats")
  public Resp<Map<String, Object>> stats(HttpServletRequest request) {
    try {
      return Resp.success(btzySvc.stats(uid(request), clientIp(request)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  private Integer uid(HttpServletRequest request) {
    LoginSes ses = (LoginSes) request.getAttribute(AuthGate.LOGIN_SESSION_ATTR);
    return ses == null ? null : ses.getUserId();
  }

  private String clientIp(HttpServletRequest request) {
    if (request == null) {
      return "";
    }
    String[] keys = new String[] { "CF-Connecting-IP", "X-Real-IP", "X-Forwarded-For" };
    for (String key : keys) {
      String raw = request.getHeader(key);
      if (raw == null || raw.trim().isEmpty()) {
        continue;
      }
      if ("X-Forwarded-For".equalsIgnoreCase(key) && raw.contains(",")) {
        raw = raw.split(",")[0];
      }
      String candidate = raw == null ? "" : raw.trim();
      if (!candidate.isEmpty()) {
        return candidate;
      }
    }
    String addr = request.getRemoteAddr();
    return addr == null ? "" : addr;
  }

  private <T> Resp<T> fail(RuntimeException ex) {
    if (ex instanceof BtzyBizEx bizEx) {
      return Resp.fail(bizEx.getCode(), bizEx.getMessage());
    }
    String msg = ex == null || ex.getMessage() == null || ex.getMessage().isBlank()
      ? "request failed"
      : ex.getMessage();
    return Resp.fail(Code.ERROR, msg);
  }
}

