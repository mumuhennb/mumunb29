package com.qingka.minimal.xtgl.sjtj.sjtj.controller;

import com.qingka.minimal.common.Code;
import com.qingka.minimal.common.Resp;
import com.qingka.minimal.config.AuthGate;
import com.qingka.minimal.security.LoginSes;
import com.qingka.minimal.xtgl.sjtj.sjtj.exception.SjtjBizEx;
import com.qingka.minimal.xtgl.sjtj.sjtj.service.SjtjSvc;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController("xtglSjtjCtl")
@RequestMapping({ "/api/xtgl/sjtj", "/api/system/sjtj", "/api/system/legacy-sjtj" })
public class SjtjCtl {
  private final SjtjSvc sjtjSvc;

  public SjtjCtl(@Qualifier("xtglSjtjSvc") SjtjSvc sjtjSvc) {
    this.sjtjSvc = sjtjSvc;
  }

  @GetMapping({ "", "/", "/overview" })
  public Resp<Map<String, Object>> overview(
    @RequestParam(defaultValue = "false") boolean refreshAi,
    @RequestHeader(value = "X-DeepSeek-Key", required = false) String deepSeekKey,
    HttpServletRequest request
  ) {
    try {
      String requestApiKey = deepSeekKey == null ? "" : deepSeekKey.trim();
      return Resp.success(sjtjSvc.getOverview(resolveUid(request), refreshAi, requestApiKey));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  private Integer resolveUid(HttpServletRequest request) {
    LoginSes ses = (LoginSes) request.getAttribute(AuthGate.LOGIN_SESSION_ATTR);
    return ses == null ? null : ses.getUserId();
  }

  private <T> Resp<T> fail(RuntimeException ex) {
    if (ex instanceof SjtjBizEx bizEx) {
      return Resp.fail(bizEx.getCode(), bizEx.getMessage());
    }
    String message = ex == null || ex.getMessage() == null || ex.getMessage().isBlank()
      ? "request failed"
      : ex.getMessage();
    return Resp.fail(Code.ERROR, message);
  }
}

