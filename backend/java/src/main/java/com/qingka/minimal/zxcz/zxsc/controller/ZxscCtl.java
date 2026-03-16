package com.qingka.minimal.zxcz.zxsc.controller;

import com.qingka.common.exception.BizException;
import com.qingka.minimal.common.Code;
import com.qingka.minimal.common.Resp;
import com.qingka.minimal.config.AuthGate;
import com.qingka.minimal.security.LoginSes;
import com.qingka.minimal.zxcz.zxsc.dto.ZxscSaveReq;
import com.qingka.minimal.zxcz.zxsc.dto.ZxscTestPayReq;
import com.qingka.minimal.zxcz.zxsc.dto.ZxscWithdrawReq;
import com.qingka.minimal.zxcz.zxsc.service.ZxscSvc;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import java.util.function.Supplier;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/zxcz/zxsc")
public class ZxscCtl {
  private final ZxscSvc zxscSvc;

  public ZxscCtl(ZxscSvc zxscSvc) {
    this.zxscSvc = zxscSvc;
  }

  @GetMapping({ "", "/", "/config" })
  public Resp<Map<String, Object>> config(HttpServletRequest request) {
    return run(() -> zxscSvc.getConfig(uid(request)));
  }

  @PostMapping("/config/save")
  public Resp<Map<String, Object>> save(@RequestBody(required = false) ZxscSaveReq req, HttpServletRequest request) {
    return run(() -> zxscSvc.saveConfig(uid(request), req));
  }

  @PostMapping("/yqm/reset")
  public Resp<Map<String, Object>> resetYqm(HttpServletRequest request) {
    return run(() -> zxscSvc.refreshYqm(uid(request)));
  }

  @GetMapping("/stats")
  public Resp<Map<String, Object>> stats(HttpServletRequest request) {
    return run(() -> zxscSvc.getStats(uid(request)));
  }

  @PostMapping("/withdraw/submit")
  public Resp<Map<String, Object>> submitWithdraw(
    @RequestBody(required = false) ZxscWithdrawReq req,
    HttpServletRequest request
  ) {
    return run(() -> zxscSvc.submitWithdraw(uid(request), req));
  }

  @PostMapping("/test-pay")
  public Resp<Map<String, Object>> testPay(
    @RequestBody(required = false) ZxscTestPayReq req,
    HttpServletRequest request
  ) {
    return run(() -> zxscSvc.testPay(uid(request), req));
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
