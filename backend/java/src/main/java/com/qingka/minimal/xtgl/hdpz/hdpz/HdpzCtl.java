package com.qingka.minimal.xtgl.hdpz.hdpz;

import com.qingka.minimal.common.Code;
import com.qingka.minimal.common.PageData;
import com.qingka.minimal.common.Resp;
import com.qingka.minimal.config.AuthGate;
import com.qingka.minimal.security.LoginSes;
import com.qingka.minimal.xtgl.hdpz.hdpz.dto.HdpzDeleteReq;
import com.qingka.minimal.xtgl.hdpz.hdpz.dto.HdpzReceiveReq;
import com.qingka.minimal.xtgl.hdpz.hdpz.dto.HdpzSaveReq;
import com.qingka.minimal.xtgl.hdpz.hdpz.exception.HdpzBizEx;
import com.qingka.minimal.xtgl.hdpz.hdpz.service.HdpzSvc;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController("xtglHdpzHdpzCtl")
@RequestMapping("/api/xtgl/hdpz/hdpz")
public class HdpzCtl {
  private final HdpzSvc hdpzSvc;

  public HdpzCtl(HdpzSvc hdpzSvc) {
    this.hdpzSvc = hdpzSvc;
  }

  @GetMapping({ "", "/", "/list" })
  public Resp<PageData<Map<String, Object>>> list(
    @RequestParam(defaultValue = "1") int page,
    @RequestParam(defaultValue = "10") int size,
    @RequestParam(required = false) String keyword,
    @RequestParam(required = false) String type,
    @RequestParam(required = false) Integer status,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(hdpzSvc.listActivities(uid(request), page, size, keyword, type, status));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping({ "", "/", "/save" })
  public Resp<Integer> save(@RequestBody(required = false) HdpzSaveReq request, HttpServletRequest requestRef) {
    try {
      return Resp.success(hdpzSvc.saveActivity(uid(requestRef), request));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @DeleteMapping({ "", "/", "/delete" })
  public Resp<Boolean> delete(@RequestBody(required = false) HdpzDeleteReq request, HttpServletRequest requestRef) {
    try {
      return Resp.success(hdpzSvc.deleteActivities(uid(requestRef), request == null ? null : request.getIds()));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/logs")
  public Resp<PageData<Map<String, Object>>> logs(
    @RequestParam(defaultValue = "1") int page,
    @RequestParam(defaultValue = "10") int size,
    @RequestParam(required = false) Integer uid,
    @RequestParam(required = false) Integer hid,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(hdpzSvc.listReceiveLogs(this.uid(request), page, size, uid, hid));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @DeleteMapping("/logs")
  public Resp<Boolean> deleteLogs(@RequestBody(required = false) HdpzDeleteReq request, HttpServletRequest requestRef) {
    try {
      return Resp.success(hdpzSvc.deleteReceiveLogs(uid(requestRef), request == null ? null : request.getIds()));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/user/summary")
  public Resp<Map<String, Object>> userSummary(
    @RequestParam(defaultValue = "3") int limit,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(hdpzSvc.userSummary(uid(request), limit));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/user/list")
  public Resp<PageData<Map<String, Object>>> userList(
    @RequestParam(defaultValue = "1") int page,
    @RequestParam(defaultValue = "10") int size,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(hdpzSvc.userList(uid(request), page, size));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PutMapping("/user/receive")
  public Resp<Boolean> receive(@RequestBody(required = false) HdpzReceiveReq request, HttpServletRequest requestRef) {
    try {
      return Resp.success(hdpzSvc.receiveReward(uid(requestRef), request == null ? null : request.getHid()));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  private Integer uid(HttpServletRequest request) {
    LoginSes session = (LoginSes) request.getAttribute(AuthGate.LOGIN_SESSION_ATTR);
    return session == null ? null : session.getUserId();
  }

  private <T> Resp<T> fail(RuntimeException ex) {
    if (ex instanceof HdpzBizEx bizEx) {
      return Resp.fail(bizEx.getCode(), bizEx.getMessage());
    }
    return Resp.fail(Code.ERROR, ex.getMessage());
  }
}
