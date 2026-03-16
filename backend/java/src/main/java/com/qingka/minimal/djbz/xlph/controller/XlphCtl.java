package com.qingka.minimal.djbz.xlph.controller;

import com.qingka.common.exception.BizException;
import com.qingka.minimal.common.Code;
import com.qingka.minimal.common.Resp;
import com.qingka.minimal.config.AuthGate;
import com.qingka.minimal.djbz.xlph.service.XlphSvc;
import com.qingka.minimal.security.LoginSes;
import jakarta.servlet.http.HttpServletRequest;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController("djbzXlphCtl")
@RequestMapping({ "/api/djbz/xlph" })
public class XlphCtl {
  private final XlphSvc xlphSvc;

  public XlphCtl(XlphSvc xlphSvc) {
    this.xlphSvc = xlphSvc;
  }

  @GetMapping({ "", "/list" })
  public Resp<Map<String, Object>> listByGet(
    @RequestParam(required = false) Map<String, String> queryParams,
    HttpServletRequest request
  ) {
    return run(() -> xlphSvc.list(uid(request), mergeParams(null, queryParams)));
  }

  @PostMapping({ "", "/list" })
  public Resp<Map<String, Object>> listByPost(
    @RequestBody(required = false) Map<String, Object> payload,
    @RequestParam(required = false) Map<String, String> queryParams,
    HttpServletRequest request
  ) {
    return run(() -> xlphSvc.list(uid(request), mergeParams(payload, queryParams)));
  }

  private Integer uid(HttpServletRequest request) {
    LoginSes ses = (LoginSes) request.getAttribute(AuthGate.LOGIN_SESSION_ATTR);
    return ses == null ? null : ses.getUserId();
  }

  private Map<String, Object> mergeParams(Map<String, Object> payload, Map<String, String> queryParams) {
    Map<String, Object> merged = payload == null ? new LinkedHashMap<>() : new LinkedHashMap<>(payload);
    if (queryParams == null || queryParams.isEmpty()) {
      return merged;
    }
    for (Map.Entry<String, String> entry : queryParams.entrySet()) {
      if (entry.getValue() == null) {
        continue;
      }
      merged.putIfAbsent(entry.getKey(), entry.getValue());
    }
    return merged;
  }

  private <T> Resp<T> run(Supplier<T> action) {
    try {
      return Resp.success(action.get());
    } catch (BizException ex) {
      return Resp.fail(ex.getCode(), ex.getMessage());
    } catch (RuntimeException ex) {
      String message = ex.getMessage() == null || ex.getMessage().isBlank() ? "request failed" : ex.getMessage();
      return Resp.fail(Code.ERROR, message);
    }
  }
}
