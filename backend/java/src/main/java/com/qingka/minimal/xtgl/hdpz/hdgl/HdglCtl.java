package com.qingka.minimal.xtgl.hdpz.hdgl;

import com.qingka.minimal.common.Code;
import com.qingka.minimal.common.PageData;
import com.qingka.minimal.common.Resp;
import com.qingka.minimal.config.AuthGate;
import com.qingka.minimal.security.LoginSes;
import com.qingka.minimal.xtgl.hdpz.hdgl.dto.HdglDeleteReq;
import com.qingka.minimal.xtgl.hdpz.hdgl.exception.HdglBizEx;
import com.qingka.minimal.xtgl.hdpz.hdgl.service.HdglSvc;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController("xtglHdpzHdglCtl")
@RequestMapping("/api/xtgl/hdpz/hdgl")
public class HdglCtl {
  private final HdglSvc hdglSvc;

  public HdglCtl(HdglSvc hdglSvc) {
    this.hdglSvc = hdglSvc;
  }

  @GetMapping({ "", "/", "/list", "/logs" })
  public Resp<PageData<Map<String, Object>>> list(
    @RequestParam(defaultValue = "1") int page,
    @RequestParam(defaultValue = "10") int size,
    @RequestParam(required = false) Integer uid,
    @RequestParam(required = false) Integer hid,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(hdglSvc.listLogs(this.uid(request), page, size, uid, hid));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @DeleteMapping({ "", "/", "/delete", "/logs" })
  public Resp<Boolean> delete(
    @RequestBody(required = false) HdglDeleteReq request,
    HttpServletRequest requestRef
  ) {
    try {
      return Resp.success(hdglSvc.deleteLogs(uid(requestRef), request == null ? null : request.getIds()));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  private Integer uid(HttpServletRequest request) {
    LoginSes session = (LoginSes) request.getAttribute(AuthGate.LOGIN_SESSION_ATTR);
    return session == null ? null : session.getUserId();
  }

  private <T> Resp<T> fail(RuntimeException ex) {
    if (ex instanceof HdglBizEx bizEx) {
      return Resp.fail(bizEx.getCode(), bizEx.getMessage());
    }
    return Resp.fail(Code.ERROR, ex.getMessage());
  }
}
