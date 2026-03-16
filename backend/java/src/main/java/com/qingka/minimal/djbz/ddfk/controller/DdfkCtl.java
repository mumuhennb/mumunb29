package com.qingka.minimal.djbz.ddfk.controller;

import com.qingka.minimal.common.Code;
import com.qingka.minimal.common.Resp;
import com.qingka.minimal.config.AuthGate;
import com.qingka.minimal.djbz.ddfk.dto.DdfkActionReq;
import com.qingka.minimal.djbz.ddfk.dto.DdfkCreateReq;
import com.qingka.minimal.djbz.ddfk.dto.DdfkIdReq;
import com.qingka.minimal.djbz.ddfk.dto.DdfkLbReq;
import com.qingka.minimal.djbz.ddfk.dto.DdfkMsgReq;
import com.qingka.minimal.djbz.ddfk.exception.DdfkBizEx;
import com.qingka.minimal.djbz.ddfk.service.DdfkSvc;
import com.qingka.minimal.djbz.ddfk.vo.DdfkDetailVo;
import com.qingka.minimal.djbz.ddfk.vo.DdfkPgVo;
import com.qingka.minimal.security.LoginSes;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController("djbzDdfkCtl")
@RequestMapping({ "/api/djbz/ddfk" })
public class DdfkCtl {
  private final DdfkSvc ddfkSvc;

  public DdfkCtl(DdfkSvc ddfkSvc) {
    this.ddfkSvc = ddfkSvc;
  }

  @GetMapping({ "", "/", "/list" })
  public Resp<DdfkPgVo> list(@ModelAttribute DdfkLbReq req, HttpServletRequest request) {
    try {
      return Resp.success(ddfkSvc.list(uid(request), req));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/detail/{gid}")
  public Resp<DdfkDetailVo> detail(@PathVariable("gid") Integer gid, HttpServletRequest request) {
    try {
      return Resp.success(ddfkSvc.detail(uid(request), gid));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/create")
  public Resp<Integer> create(@RequestBody(required = false) DdfkCreateReq req, HttpServletRequest request) {
    try {
      return Resp.success(ddfkSvc.create(uid(request), req));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/message")
  public Resp<Boolean> message(@RequestBody(required = false) DdfkMsgReq req, HttpServletRequest request) {
    try {
      return Resp.success(ddfkSvc.send(uid(request), req));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/upload")
  public Resp<String> upload(
    @RequestParam("gid") Integer gid,
    @RequestParam("file") MultipartFile file,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(ddfkSvc.uploadImage(uid(request), gid, file));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/read")
  public Resp<Boolean> read(@RequestBody(required = false) DdfkIdReq req, HttpServletRequest request) {
    try {
      return Resp.success(ddfkSvc.markRead(uid(request), req));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/finish")
  public Resp<Boolean> finish(@RequestBody(required = false) DdfkActionReq req, HttpServletRequest request) {
    try {
      return Resp.success(ddfkSvc.finish(uid(request), req));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/close")
  public Resp<Boolean> close(@RequestBody(required = false) DdfkActionReq req, HttpServletRequest request) {
    try {
      return Resp.success(ddfkSvc.close(uid(request), req));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/ignore")
  public Resp<Boolean> ignore(@RequestBody(required = false) DdfkActionReq req, HttpServletRequest request) {
    try {
      return Resp.success(ddfkSvc.ignore(uid(request), req));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/remove")
  public Resp<Boolean> remove(@RequestBody(required = false) DdfkIdReq req, HttpServletRequest request) {
    try {
      return Resp.success(ddfkSvc.remove(uid(request), req));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  private Integer uid(HttpServletRequest request) {
    LoginSes ses = (LoginSes) request.getAttribute(AuthGate.LOGIN_SESSION_ATTR);
    return ses == null ? null : ses.getUserId();
  }

  private <T> Resp<T> fail(RuntimeException ex) {
    if (ex instanceof DdfkBizEx bizEx) {
      return Resp.fail(bizEx.getCode(), bizEx.getMessage());
    }
    String message = ex.getMessage();
    return Resp.fail(Code.ERROR, message == null || message.isBlank() ? "request failed" : message);
  }
}
