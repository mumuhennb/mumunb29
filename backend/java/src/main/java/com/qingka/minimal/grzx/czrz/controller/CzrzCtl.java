package com.qingka.minimal.grzx.czrz.controller;

import com.qingka.common.exception.BizException;
import com.qingka.minimal.common.Code;
import com.qingka.minimal.common.Resp;
import com.qingka.minimal.config.AuthGate;
import com.qingka.minimal.grzx.czrz.dto.CzrzClearReq;
import com.qingka.minimal.grzx.czrz.dto.CzrzExportReq;
import com.qingka.minimal.grzx.czrz.dto.CzrzListReq;
import com.qingka.minimal.grzx.czrz.service.CzrzSvc;
import com.qingka.minimal.grzx.czrz.vo.CzrzClearRes;
import com.qingka.minimal.grzx.czrz.vo.CzrzItemVo;
import com.qingka.minimal.grzx.czrz.vo.CzrzPageVo;
import com.qingka.minimal.security.LoginSes;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.function.Supplier;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/grzx/czrz")
public class CzrzCtl {
  private final CzrzSvc czrzSvc;

  public CzrzCtl(CzrzSvc czrzSvc) {
    this.czrzSvc = czrzSvc;
  }

  @PostMapping({ "", "/", "/list" })
  public Resp<CzrzPageVo> list(@RequestBody(required = false) CzrzListReq request, HttpServletRequest requestRef) {
    return run(() -> czrzSvc.list(uid(requestRef), request));
  }

  @GetMapping("/detail/{id}")
  public Resp<CzrzItemVo> detail(@PathVariable("id") Integer id, HttpServletRequest requestRef) {
    return run(() -> czrzSvc.detail(uid(requestRef), id));
  }

  @GetMapping("/types")
  public Resp<List<String>> types(HttpServletRequest requestRef) {
    return run(() -> czrzSvc.listTypes(uid(requestRef)));
  }

  @PostMapping("/clear")
  public Resp<CzrzClearRes> clear(@RequestBody(required = false) CzrzClearReq request, HttpServletRequest requestRef) {
    return run(() -> new CzrzClearRes(czrzSvc.clear(uid(requestRef), request)));
  }

  @PostMapping("/export")
  public Resp<CzrzPageVo> export(@RequestBody(required = false) CzrzExportReq request, HttpServletRequest requestRef) {
    return run(() -> czrzSvc.export(uid(requestRef), request));
  }

  private Integer uid(HttpServletRequest request) {
    LoginSes session = (LoginSes) request.getAttribute(AuthGate.LOGIN_SESSION_ATTR);
    return session == null ? null : session.getUserId();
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
