package com.qingka.minimal.grzx.wdjg.controller;

import com.qingka.common.exception.BizException;
import com.qingka.minimal.common.Code;
import com.qingka.minimal.common.Resp;
import com.qingka.minimal.config.AuthGate;
import com.qingka.minimal.grzx.wdjg.service.WdjgSvc;
import com.qingka.minimal.security.LoginSes;
import jakarta.servlet.http.HttpServletRequest;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping({"/api/grzx/wdjg", "/api/user-center/classprice"})
public class WdjgCtl {
  private final WdjgSvc wdjgSvc;

  public WdjgCtl(WdjgSvc wdjgSvc) {
    this.wdjgSvc = wdjgSvc;
  }

  @GetMapping("/fenlei-options")
  public Resp<List<Map<String, Object>>> fenleiOptions(HttpServletRequest request) {
    return run(() -> wdjgSvc.fenleiOptions(uid(request)));
  }

  @PostMapping({"", "/list"})
  public Resp<Map<String, Object>> list(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    return run(() -> wdjgSvc.list(uid(request), payload == null ? new LinkedHashMap<>() : new LinkedHashMap<>(payload)));
  }

  private Integer uid(HttpServletRequest request) {
    LoginSes ses = (LoginSes) request.getAttribute(AuthGate.LOGIN_SESSION_ATTR);
    return ses == null ? null : ses.getUserId();
  }

  private <T> Resp<T> run(Supplier<T> action) {
    try {
      return Resp.success(action.get());
    } catch (BizException ex) {
      return Resp.fail(ex.getCode(), ex.getMessage());
    } catch (RuntimeException ex) {
      String message = ex.getMessage() == null || ex.getMessage().isBlank()
        ? "\u64CD\u4F5C\u5931\u8D25"
        : ex.getMessage();
      return Resp.fail(Code.ERROR, message);
    }
  }
}
