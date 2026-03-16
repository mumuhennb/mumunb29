package com.qingka.minimal.grzx.tzsz.controller;

import com.qingka.common.exception.BizException;
import com.qingka.minimal.common.Code;
import com.qingka.minimal.common.Resp;
import com.qingka.minimal.config.AuthGate;
import com.qingka.minimal.grzx.tzsz.dto.TzszSaveReq;
import com.qingka.minimal.grzx.tzsz.dto.TzszSettingsRes;
import com.qingka.minimal.grzx.tzsz.dto.TzszShowdocQrcodeRes;
import com.qingka.minimal.grzx.tzsz.dto.TzszShowdocScanReq;
import com.qingka.minimal.grzx.tzsz.dto.TzszShowdocScanRes;
import com.qingka.minimal.grzx.tzsz.dto.TzszTestReq;
import com.qingka.minimal.grzx.tzsz.dto.TzszTestRes;
import com.qingka.minimal.grzx.tzsz.service.TzszSvc;
import com.qingka.minimal.security.LoginSes;
import jakarta.servlet.http.HttpServletRequest;
import java.util.function.Supplier;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping({"/api/grzx/tzsz", "/api/user-center/notify"})
public class TzszCtl {
  private final TzszSvc tzszSvc;

  public TzszCtl(TzszSvc tzszSvc) {
    this.tzszSvc = tzszSvc;
  }

  @GetMapping("/settings")
  public Resp<TzszSettingsRes> settings(HttpServletRequest request) {
    return run(() -> tzszSvc.getSettings(uid(request)));
  }

  @PostMapping("/save")
  public Resp<Boolean> save(@RequestBody TzszSaveReq req, HttpServletRequest request) {
    return run(() -> {
      tzszSvc.saveAll(uid(request), req);
      return true;
    });
  }

  @PostMapping("/test")
  public Resp<TzszTestRes> test(@RequestBody TzszTestReq req, HttpServletRequest request) {
    return run(() -> tzszSvc.testNotify(uid(request), req));
  }

  @GetMapping("/showdoc/qrcode")
  public Resp<TzszShowdocQrcodeRes> showdocQrcode(HttpServletRequest request) {
    return run(() -> {
      uid(request);
      return tzszSvc.getShowdocQrcode();
    });
  }

  @PostMapping("/showdoc/scan-status")
  public Resp<TzszShowdocScanRes> showdocScanStatus(@RequestBody TzszShowdocScanReq req, HttpServletRequest request) {
    return run(() -> tzszSvc.checkShowdocScan(uid(request), req));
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
