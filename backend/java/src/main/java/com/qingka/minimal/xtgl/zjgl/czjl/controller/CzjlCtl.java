package com.qingka.minimal.xtgl.zjgl.czjl.controller;

import com.qingka.minimal.common.Code;
import com.qingka.minimal.common.PageData;
import com.qingka.minimal.common.Resp;
import com.qingka.minimal.config.AuthGate;
import com.qingka.minimal.security.LoginSes;
import com.qingka.minimal.xtgl.zjgl.czjl.exception.CzjlBizEx;
import com.qingka.minimal.xtgl.zjgl.czjl.service.CzjlSvc;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController("xtglZjglCzjlCtl")
@RequestMapping({
  "/api/xtgl/zjgl/czjl",
  "/api/system/paylist",
  "/api/system/legacy-paylist"
})
public class CzjlCtl {
  private final CzjlSvc czjlSvc;

  public CzjlCtl(CzjlSvc czjlSvc) {
    this.czjlSvc = czjlSvc;
  }

  @GetMapping({"", "/", "/list"})
  public Resp<PageData<Map<String, Object>>> list(
    @RequestParam(defaultValue = "1") Integer page,
    @RequestParam(defaultValue = "15") Integer size,
    @RequestParam(required = false) String keyword,
    @RequestParam(required = false) String status,
    @RequestParam(required = false) String paytype,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(
        czjlSvc.list(uid(request), pos(page, 1), pos(size, 15), keyword, status, paytype)
      );
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  private Integer uid(HttpServletRequest request) {
    LoginSes ses = (LoginSes) request.getAttribute(AuthGate.LOGIN_SESSION_ATTR);
    return ses == null ? null : ses.getUserId();
  }

  private int pos(Integer value, int dft) {
    if (value == null || value <= 0) {
      return dft;
    }
    return value;
  }

  private <T> Resp<T> fail(RuntimeException ex) {
    if (ex instanceof CzjlBizEx bizEx) {
      return Resp.fail(bizEx.getCode(), bizEx.getMessage());
    }
    return Resp.fail(Code.ERROR, ex.getMessage());
  }
}
