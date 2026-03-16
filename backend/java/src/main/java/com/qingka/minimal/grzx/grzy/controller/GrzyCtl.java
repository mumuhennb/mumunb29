package com.qingka.minimal.grzx.grzy.controller;

import com.qingka.common.exception.BizException;
import com.qingka.minimal.common.Code;
import com.qingka.minimal.common.Resp;
import com.qingka.minimal.config.AuthGate;
import com.qingka.minimal.grzx.grzy.dto.GrzyInviteCodeRes;
import com.qingka.minimal.grzx.grzy.dto.GrzyKeyActionRes;
import com.qingka.minimal.grzx.grzy.dto.GrzyParentMigrateReq;
import com.qingka.minimal.grzx.grzy.dto.GrzyPasswordUpdateReq;
import com.qingka.minimal.grzx.grzy.dto.GrzyProfileUpdateReq;
import com.qingka.minimal.grzx.grzy.service.GrzySvc;
import com.qingka.minimal.security.LoginSes;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.function.Supplier;

@RestController
@RequestMapping("/api/grzx/grzy")
public class GrzyCtl {
  private final GrzySvc grzySvc;

  public GrzyCtl(GrzySvc grzySvc) {
    this.grzySvc = grzySvc;
  }

  @GetMapping("/info")
  public Resp<Map<String, Object>> infoGet(HttpServletRequest request) {
    return run(() -> grzySvc.info(uid(request)));
  }

  @PostMapping("/info")
  public Resp<Map<String, Object>> infoPost(HttpServletRequest request) {
    return run(() -> grzySvc.info(uid(request)));
  }

  @PostMapping("/profile/update")
  public Resp<Boolean> updateProfile(@RequestBody GrzyProfileUpdateReq req, HttpServletRequest request) {
    return run(() -> {
      grzySvc.updateProfile(uid(request), req);
      return true;
    });
  }

  @PostMapping("/password/update")
  public Resp<Boolean> updatePassword(@RequestBody GrzyPasswordUpdateReq req, HttpServletRequest request) {
    return run(() -> {
      grzySvc.updatePassword(uid(request), req);
      return true;
    });
  }

  @PostMapping("/parent/migrate")
  public Resp<Map<String, Object>> migrateParent(
    @RequestBody(required = false) GrzyParentMigrateReq req,
    HttpServletRequest request
  ) {
    return run(() -> grzySvc.migrateParent(uid(request), req));
  }

  @PostMapping("/key/open")
  public Resp<GrzyKeyActionRes> openApiKey(HttpServletRequest request) {
    return run(() -> grzySvc.openApiKey(uid(request)));
  }

  @PostMapping("/key/refresh")
  public Resp<GrzyKeyActionRes> refreshApiKey(HttpServletRequest request) {
    return run(() -> grzySvc.refreshApiKey(uid(request)));
  }

  @PostMapping("/key/close")
  public Resp<GrzyKeyActionRes> closeApiKey(HttpServletRequest request) {
    return run(() -> grzySvc.closeApiKey(uid(request)));
  }

  @PostMapping("/invite-code/regenerate")
  public Resp<GrzyInviteCodeRes> regenerateInviteCode(HttpServletRequest request) {
    return run(() -> grzySvc.regenerateInviteCode(uid(request)));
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
