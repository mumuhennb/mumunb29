package com.qingka.minimal.grzx.zysq.controller;

import com.qingka.common.exception.BizException;
import com.qingka.minimal.common.Code;
import com.qingka.minimal.common.Resp;
import com.qingka.minimal.config.AuthGate;
import com.qingka.minimal.grzx.zysq.dto.ZysqApplyReq;
import com.qingka.minimal.grzx.zysq.service.ZysqSvc;
import com.qingka.minimal.security.LoginSes;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import java.util.function.Supplier;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/grzx/zysq")
public class ZysqCtl {
  private final ZysqSvc zysqSvc;

  public ZysqCtl(ZysqSvc zysqSvc) {
    this.zysqSvc = zysqSvc;
  }

  @GetMapping("/plans")
  public Resp<Map<String, Object>> plans(
    @RequestParam(defaultValue = "1") int page,
    @RequestParam(defaultValue = "10") int limit,
    @RequestParam(defaultValue = "false") boolean needPage,
    @RequestParam(required = false) Integer status,
    @RequestParam(required = false) String keyword,
    HttpServletRequest request
  ) {
    return run(() -> zysqSvc.listPlans(uid(request), page, limit, needPage, status, keyword));
  }

  @GetMapping("/records")
  public Resp<Map<String, Object>> records(
    @RequestParam(defaultValue = "1") int page,
    @RequestParam(defaultValue = "10") int limit,
    @RequestParam(required = false) Integer categoryId,
    @RequestParam(required = false) Integer status,
    @RequestParam(required = false) String startTime,
    @RequestParam(required = false) String endTime,
    HttpServletRequest request
  ) {
    return run(() -> zysqSvc.listRecords(uid(request), page, limit, categoryId, status, startTime, endTime));
  }

  @PostMapping("/apply")
  public Resp<Map<String, Object>> apply(@RequestBody(required = false) ZysqApplyReq req, HttpServletRequest request) {
    Integer configId = req == null ? null : req.getConfigId();
    return run(() -> zysqSvc.apply(uid(request), configId));
  }

  @PostMapping("/records/{recordId}/redeem")
  public Resp<Map<String, Object>> redeem(@PathVariable Integer recordId, HttpServletRequest request) {
    return run(() -> zysqSvc.redeem(uid(request), recordId));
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
      String msg = ex.getMessage() == null || ex.getMessage().isBlank() ? "操作失败" : ex.getMessage();
      return Resp.fail(Code.ERROR, msg);
    }
  }
}
