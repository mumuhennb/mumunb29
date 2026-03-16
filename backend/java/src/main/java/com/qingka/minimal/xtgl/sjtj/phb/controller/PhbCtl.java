package com.qingka.minimal.xtgl.sjtj.phb.controller;

import com.qingka.minimal.common.Code;
import com.qingka.minimal.common.Resp;
import com.qingka.minimal.config.AuthGate;
import com.qingka.minimal.security.LoginSes;
import com.qingka.minimal.xtgl.sjtj.phb.exception.PhbBizEx;
import com.qingka.minimal.xtgl.sjtj.phb.service.PhbSvc;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController("xtglSjtjPhbCtl")
@RequestMapping({ "/api/xtgl/sjtj/phb", "/api/system/phb", "/api/system/legacy-phb" })
public class PhbCtl {
  private final PhbSvc phbSvc;

  public PhbCtl(@Qualifier("xtglSjtjPhbSvc") PhbSvc phbSvc) {
    this.phbSvc = phbSvc;
  }

  @GetMapping({ "", "/", "/overview" })
  public Resp<Map<String, Object>> overview(
    @RequestParam(defaultValue = "this-week") String period,
    @RequestParam(required = false) String date,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(phbSvc.getOverview(resolveUid(request), period, date));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  private Integer resolveUid(HttpServletRequest request) {
    LoginSes ses = (LoginSes) request.getAttribute(AuthGate.LOGIN_SESSION_ATTR);
    return ses == null ? null : ses.getUserId();
  }

  private <T> Resp<T> fail(RuntimeException ex) {
    if (ex instanceof PhbBizEx bizEx) {
      return Resp.fail(bizEx.getCode(), bizEx.getMessage());
    }
    String message = ex == null || ex.getMessage() == null || ex.getMessage().isBlank()
      ? "request failed"
      : ex.getMessage();
    return Resp.fail(Code.ERROR, message);
  }
}
