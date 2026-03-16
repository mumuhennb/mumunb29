package com.qingka.minimal.grzx.dlgl.controller;

import com.qingka.common.exception.BizException;
import com.qingka.minimal.common.Code;
import com.qingka.minimal.common.Resp;
import com.qingka.minimal.config.AuthGate;
import com.qingka.minimal.grzx.dlgl.dto.DlglActiveReq;
import com.qingka.minimal.grzx.dlgl.dto.DlglAddReq;
import com.qingka.minimal.grzx.dlgl.dto.DlglBatchDeleteReq;
import com.qingka.minimal.grzx.dlgl.dto.DlglInviteReq;
import com.qingka.minimal.grzx.dlgl.dto.DlglLevelOptionsRes;
import com.qingka.minimal.grzx.dlgl.dto.DlglListQuery;
import com.qingka.minimal.grzx.dlgl.dto.DlglPasswordResetReq;
import com.qingka.minimal.grzx.dlgl.dto.DlglRateReq;
import com.qingka.minimal.grzx.dlgl.dto.DlglUidMoneyReq;
import com.qingka.minimal.grzx.dlgl.dto.DlglUidReq;
import com.qingka.minimal.grzx.dlgl.service.DlglSvc;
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
@RequestMapping("/api/grzx/dlgl")
public class DlglCtl {
  private final DlglSvc dlglSvc;

  public DlglCtl(DlglSvc dlglSvc) {
    this.dlglSvc = dlglSvc;
  }

  @GetMapping("/list")
  public Resp<Map<String, Object>> list(
    @RequestParam(defaultValue = "1") int current,
    @RequestParam(defaultValue = "20") int size,
    @RequestParam(required = false) Integer type,
    @RequestParam(required = false) String qq,
    @RequestParam(required = false) String status,
    HttpServletRequest request
  ) {
    DlglListQuery query = new DlglListQuery();
    query.setCurrent(current);
    query.setSize(size);
    query.setType(type);
    query.setQq(qq);
    query.setStatus(status);
    return run(() -> dlglSvc.listAgents(uid(request), query));
  }

  @GetMapping("/detail/{uid}")
  public Resp<Map<String, Object>> detail(@PathVariable("uid") Integer uid, HttpServletRequest request) {
    return run(() -> dlglSvc.agentDetail(uid(request), uid));
  }

  @GetMapping("/levels")
  public Resp<DlglLevelOptionsRes> levels(HttpServletRequest request) {
    return run(() -> dlglSvc.levelOptions(uid(request)));
  }

  @PostMapping("/add")
  public Resp<Boolean> add(@RequestBody DlglAddReq req, HttpServletRequest request) {
    return run(() -> {
      dlglSvc.addAgent(uid(request), req, clientIp(request));
      return true;
    });
  }

  @PostMapping("/recharge")
  public Resp<Boolean> recharge(@RequestBody DlglUidMoneyReq req, HttpServletRequest request) {
    return run(() -> {
      dlglSvc.rechargeAgent(uid(request), req, clientIp(request));
      return true;
    });
  }

  @PostMapping("/deduct")
  public Resp<Boolean> deduct(@RequestBody DlglUidMoneyReq req, HttpServletRequest request) {
    return run(() -> {
      dlglSvc.deductAgent(uid(request), req, clientIp(request));
      return true;
    });
  }

  @PostMapping("/cross-recharge")
  public Resp<Boolean> crossRecharge(@RequestBody DlglUidMoneyReq req, HttpServletRequest request) {
    return run(() -> {
      dlglSvc.crossRecharge(uid(request), req, clientIp(request));
      return true;
    });
  }

  @PostMapping("/rate")
  public Resp<Boolean> rate(@RequestBody DlglRateReq req, HttpServletRequest request) {
    return run(() -> {
      dlglSvc.updateRate(uid(request), req, clientIp(request));
      return true;
    });
  }

  @PostMapping("/key/open")
  public Resp<Boolean> openKey(@RequestBody DlglUidReq req, HttpServletRequest request) {
    return run(() -> {
      dlglSvc.openAgentKey(uid(request), req, clientIp(request));
      return true;
    });
  }

  @PostMapping("/key/close")
  public Resp<Boolean> closeKey(@RequestBody DlglUidReq req, HttpServletRequest request) {
    return run(() -> {
      dlglSvc.closeAgentKey(uid(request), req, clientIp(request));
      return true;
    });
  }

  @PostMapping("/invite-code")
  public Resp<Boolean> inviteCode(@RequestBody DlglInviteReq req, HttpServletRequest request) {
    return run(() -> {
      dlglSvc.setInviteCode(uid(request), req, clientIp(request));
      return true;
    });
  }

  @PostMapping("/cz-auth/toggle")
  public Resp<Boolean> toggleCzAuth(@RequestBody DlglUidReq req, HttpServletRequest request) {
    return run(() -> {
      dlglSvc.toggleOnlineRechargeAuth(uid(request), req, clientIp(request));
      return true;
    });
  }

  @PostMapping("/password/reset")
  public Resp<Boolean> resetPassword(@RequestBody DlglPasswordResetReq req, HttpServletRequest request) {
    return run(() -> {
      dlglSvc.resetPassword(uid(request), req, clientIp(request));
      return true;
    });
  }

  @PostMapping("/active")
  public Resp<Boolean> active(@RequestBody DlglActiveReq req, HttpServletRequest request) {
    return run(() -> {
      dlglSvc.updateActive(uid(request), req, clientIp(request));
      return true;
    });
  }

  @PostMapping("/delete")
  public Resp<Boolean> delete(@RequestBody DlglUidReq req, HttpServletRequest request) {
    return run(() -> {
      dlglSvc.deleteOne(uid(request), req, clientIp(request));
      return true;
    });
  }

  @PostMapping("/delete-batch")
  public Resp<Boolean> deleteBatch(@RequestBody DlglBatchDeleteReq req, HttpServletRequest request) {
    return run(() -> {
      dlglSvc.batchDelete(uid(request), req, clientIp(request));
      return true;
    });
  }

  private Integer uid(HttpServletRequest request) {
    LoginSes ses = (LoginSes) request.getAttribute(AuthGate.LOGIN_SESSION_ATTR);
    return ses == null ? null : ses.getUserId();
  }

  private String clientIp(HttpServletRequest request) {
    String forwarded = request.getHeader("X-Forwarded-For");
    if (forwarded != null && !forwarded.isBlank()) {
      int index = forwarded.indexOf(',');
      return index > 0 ? forwarded.substring(0, index).trim() : forwarded.trim();
    }
    String realIp = request.getHeader("X-Real-IP");
    if (realIp != null && !realIp.isBlank()) {
      return realIp.trim();
    }
    return request.getRemoteAddr();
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
