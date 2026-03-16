package com.qingka.minimal.zxcz.spfl.controller;

import com.qingka.common.exception.BizException;
import com.qingka.minimal.common.Code;
import com.qingka.minimal.common.Resp;
import com.qingka.minimal.config.AuthGate;
import com.qingka.minimal.security.LoginSes;
import com.qingka.minimal.zxcz.spfl.dto.SpflBatchIncreaseReq;
import com.qingka.minimal.zxcz.spfl.dto.SpflBatchStatusReq;
import com.qingka.minimal.zxcz.spfl.dto.SpflRestoreReq;
import com.qingka.minimal.zxcz.spfl.dto.SpflSaveReq;
import com.qingka.minimal.zxcz.spfl.service.SpflSvc;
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
@RequestMapping("/api/zxcz/spfl")
public class SpflCtl {
  private final SpflSvc spflSvc;

  public SpflCtl(SpflSvc spflSvc) {
    this.spflSvc = spflSvc;
  }

  @GetMapping("/categories")
  public Resp<Map<String, Object>> categories(HttpServletRequest request) {
    return run(() -> spflSvc.categories(uid(request)));
  }

  @GetMapping({ "", "/", "/list" })
  public Resp<Map<String, Object>> list(
    @RequestParam(name = "page", required = false) Integer page,
    @RequestParam(name = "current", required = false) Integer current,
    @RequestParam(name = "size", required = false) Integer size,
    @RequestParam(name = "keyword", required = false) String keyword,
    @RequestParam(name = "fenlei", required = false) String fenlei,
    @RequestParam(name = "status", required = false) Integer status,
    HttpServletRequest request
  ) {
    int safePage = current != null ? current : (page == null ? 1 : page);
    return run(() -> spflSvc.list(uid(request), safePage, size, keyword, fenlei, status));
  }

  @PostMapping("/item/save")
  public Resp<Map<String, Object>> saveItem(
    @RequestBody(required = false) SpflSaveReq req,
    HttpServletRequest request
  ) {
    return run(() -> spflSvc.saveItem(uid(request), req));
  }

  @PostMapping("/batch/status")
  public Resp<Map<String, Object>> batchStatus(
    @RequestBody(required = false) SpflBatchStatusReq req,
    HttpServletRequest request
  ) {
    return run(() -> spflSvc.batchStatus(uid(request), req));
  }

  @PostMapping("/batch/increase-price")
  public Resp<Map<String, Object>> batchIncrease(
    @RequestBody(required = false) SpflBatchIncreaseReq req,
    HttpServletRequest request
  ) {
    return run(() -> spflSvc.batchIncrease(uid(request), req));
  }

  @PostMapping("/restore-default")
  public Resp<Map<String, Object>> restoreDefault(
    @RequestBody(required = false) SpflRestoreReq req,
    HttpServletRequest request
  ) {
    return run(() -> spflSvc.restoreDefault(uid(request), req));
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
