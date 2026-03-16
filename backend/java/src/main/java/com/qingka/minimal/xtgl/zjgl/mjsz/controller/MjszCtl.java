package com.qingka.minimal.xtgl.zjgl.mjsz.controller;

import com.qingka.minimal.common.Code;
import com.qingka.minimal.common.PageData;
import com.qingka.minimal.common.Resp;
import com.qingka.minimal.config.AuthGate;
import com.qingka.minimal.security.LoginSes;
import com.qingka.minimal.xtgl.zjgl.mjsz.dto.MjszCreateReq;
import com.qingka.minimal.xtgl.zjgl.mjsz.dto.MjszDeleteReq;
import com.qingka.minimal.xtgl.zjgl.mjsz.dto.MjszUpdateReq;
import com.qingka.minimal.xtgl.zjgl.mjsz.exception.MjszBizEx;
import com.qingka.minimal.xtgl.zjgl.mjsz.service.MjszSvc;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController("xtglZjglMjszCtl")
@RequestMapping({
  "/api/xtgl/zjgl/mjsz",
  "/api/system/mijiai",
  "/api/system/legacy-mijiai",
  "/api/system/mijia",
  "/api/system/legacy-mijia"
})
public class MjszCtl {
  private final MjszSvc mjszSvc;

  public MjszCtl(MjszSvc mjszSvc) {
    this.mjszSvc = mjszSvc;
  }

  @GetMapping({"", "/", "/list"})
  public Resp<PageData<Map<String, Object>>> list(
    @RequestParam(defaultValue = "1") Integer page,
    @RequestParam(defaultValue = "25") Integer size,
    @RequestParam(required = false) String uidKeyword,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(mjszSvc.list(uid(request), pos(page, 1), pos(size, 25), uidKeyword));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/options")
  public Resp<Map<String, Object>> options(HttpServletRequest request) {
    try {
      return Resp.success(mjszSvc.options(uid(request)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping({"", "/"})
  public Resp<Integer> create(@RequestBody(required = false) MjszCreateReq req, HttpServletRequest request) {
    try {
      return Resp.success(mjszSvc.create(uid(request), req));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PutMapping("/{mid}")
  public Resp<Boolean> update(
    @PathVariable("mid") Integer mid,
    @RequestBody(required = false) MjszUpdateReq req,
    HttpServletRequest request
  ) {
    try {
      mjszSvc.update(uid(request), mid, req);
      return Resp.success(true);
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @DeleteMapping({"", "/"})
  public Resp<Boolean> deleteBatch(@RequestBody(required = false) MjszDeleteReq req, HttpServletRequest request) {
    try {
      mjszSvc.deleteBatch(uid(request), req == null ? null : req.getIds());
      return Resp.success(true);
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
    if (ex instanceof MjszBizEx bizEx) {
      return Resp.fail(bizEx.getCode(), bizEx.getMessage());
    }
    return Resp.fail(Code.ERROR, ex.getMessage());
  }
}
