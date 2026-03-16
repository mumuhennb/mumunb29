package com.qingka.minimal.djbz.djwd.controller;

import com.qingka.common.exception.BizException;
import com.qingka.minimal.common.Code;
import com.qingka.minimal.common.Resp;
import com.qingka.minimal.config.AuthGate;
import com.qingka.minimal.djbz.djwd.dto.DjwdLbReq;
import com.qingka.minimal.djbz.djwd.dto.DjwdScReq;
import com.qingka.minimal.djbz.djwd.dto.DjwdSgReq;
import com.qingka.minimal.djbz.djwd.service.DjwdSvc;
import com.qingka.minimal.djbz.djwd.vo.DjwdCatVo;
import com.qingka.minimal.djbz.djwd.vo.DjwdDocVo;
import com.qingka.minimal.djbz.djwd.vo.DjwdExportVo;
import com.qingka.minimal.security.LoginSes;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.function.Supplier;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController("djbzDjwdCtl")
@RequestMapping({ "/api/djbz/djwd" })
public class DjwdCtl {
  private final DjwdSvc djwdSvc;

  public DjwdCtl(DjwdSvc djwdSvc) {
    this.djwdSvc = djwdSvc;
  }

  @GetMapping("/categories")
  public Resp<List<DjwdCatVo>> categories(HttpServletRequest request) {
    return run(() -> djwdSvc.categories(uid(request)));
  }

  @GetMapping({ "", "/", "/list" })
  public Resp<List<DjwdDocVo>> list(@ModelAttribute DjwdLbReq req, HttpServletRequest request) {
    return run(() -> djwdSvc.list(uid(request), req));
  }

  @GetMapping("/detail/{code}")
  public Resp<DjwdDocVo> detail(@PathVariable("code") String code, HttpServletRequest request) {
    return run(() -> djwdSvc.detail(uid(request), code));
  }

  @GetMapping("/export/{code}")
  public Resp<DjwdExportVo> export(@PathVariable("code") String code, HttpServletRequest request) {
    return run(() -> djwdSvc.export(uid(request), code));
  }

  @PostMapping("/save")
  public Resp<String> save(@RequestBody(required = false) DjwdSgReq req, HttpServletRequest request) {
    return run(() -> djwdSvc.save(uid(request), req));
  }

  @PostMapping("/remove")
  public Resp<Boolean> remove(@RequestBody(required = false) DjwdScReq req, HttpServletRequest request) {
    return run(() -> djwdSvc.remove(uid(request), req));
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
      String message = ex.getMessage() == null || ex.getMessage().isBlank() ? "request failed" : ex.getMessage();
      return Resp.fail(Code.ERROR, message);
    }
  }
}

