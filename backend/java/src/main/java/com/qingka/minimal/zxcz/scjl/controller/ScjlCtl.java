package com.qingka.minimal.zxcz.scjl.controller;

import com.qingka.common.exception.BizException;
import com.qingka.minimal.common.Code;
import com.qingka.minimal.common.Resp;
import com.qingka.minimal.config.AuthGate;
import com.qingka.minimal.security.LoginSes;
import com.qingka.minimal.zxcz.scjl.dto.ScjlOrderReq;
import com.qingka.minimal.zxcz.scjl.service.ScjlSvc;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import java.util.function.Supplier;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/zxcz/scjl")
public class ScjlCtl {
  private final ScjlSvc scjlSvc;

  public ScjlCtl(ScjlSvc scjlSvc) {
    this.scjlSvc = scjlSvc;
  }

  @GetMapping({ "", "/", "/list" })
  public Resp<Map<String, Object>> list(
    @RequestParam(name = "page", required = false) Integer page,
    @RequestParam(name = "current", required = false) Integer current,
    @RequestParam(name = "size", required = false) Integer size,
    @RequestParam(name = "keyword", required = false) String keyword,
    @RequestParam(name = "status", required = false) String status,
    HttpServletRequest request
  ) {
    int safePage = current != null ? current : (page == null ? 1 : page);
    return run(() -> scjlSvc.list(uid(request), safePage, size, keyword, status));
  }

  @GetMapping("/stats")
  public Resp<Map<String, Object>> stats(HttpServletRequest request) {
    return run(() -> scjlSvc.stats(uid(request)));
  }

  @PostMapping("/manual-complete")
  public Resp<Map<String, Object>> manualComplete(
    @RequestBody(required = false) ScjlOrderReq req,
    HttpServletRequest request
  ) {
    return run(() -> scjlSvc.manualComplete(uid(request), req));
  }

  @PostMapping("/retry")
  public Resp<Map<String, Object>> retry(@RequestBody(required = false) ScjlOrderReq req, HttpServletRequest request) {
    return run(() -> scjlSvc.retry(uid(request), req));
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
      String message = ex.getMessage() == null || ex.getMessage().isBlank() ? "操作失败" : ex.getMessage();
      return Resp.fail(Code.ERROR, message);
    }
  }
}
