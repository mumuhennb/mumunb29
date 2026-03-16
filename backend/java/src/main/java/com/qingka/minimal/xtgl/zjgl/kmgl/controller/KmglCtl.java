package com.qingka.minimal.xtgl.zjgl.kmgl.controller;

import com.qingka.minimal.common.Code;
import com.qingka.minimal.common.PageData;
import com.qingka.minimal.common.Resp;
import com.qingka.minimal.config.AuthGate;
import com.qingka.minimal.security.LoginSes;
import com.qingka.minimal.xtgl.zjgl.kmgl.dto.KmglCreateReq;
import com.qingka.minimal.xtgl.zjgl.kmgl.dto.KmglDeleteReq;
import com.qingka.minimal.xtgl.zjgl.kmgl.dto.KmglUpdateReq;
import com.qingka.minimal.xtgl.zjgl.kmgl.exception.KmglBizEx;
import com.qingka.minimal.xtgl.zjgl.kmgl.service.KmglSvc;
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

@RestController("xtglZjglKmglCtl")
@RequestMapping("/api/xtgl/zjgl/kmgl")
public class KmglCtl {
  private final KmglSvc kmglSvc;

  public KmglCtl(KmglSvc kmglSvc) {
    this.kmglSvc = kmglSvc;
  }

  @GetMapping({"", "/", "/list"})
  public Resp<PageData<Map<String, Object>>> list(
    @RequestParam(defaultValue = "1") Integer page,
    @RequestParam(defaultValue = "25") Integer size,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(kmglSvc.list(uid(request), pos(page, 1), pos(size, 25)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping({"", "/"})
  public Resp<Integer> create(@RequestBody(required = false) KmglCreateReq request, HttpServletRequest reqRef) {
    try {
      return Resp.success(kmglSvc.create(uid(reqRef), request));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PutMapping("/{id}")
  public Resp<Boolean> update(
    @PathVariable("id") Integer id,
    @RequestBody(required = false) KmglUpdateReq request,
    HttpServletRequest reqRef
  ) {
    try {
      kmglSvc.update(uid(reqRef), id, request);
      return Resp.success(true);
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/{id}/mark-used")
  public Resp<Boolean> markUsed(@PathVariable("id") Integer id, HttpServletRequest reqRef) {
    try {
      kmglSvc.markUsed(uid(reqRef), id);
      return Resp.success(true);
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @DeleteMapping({"", "/"})
  public Resp<Boolean> deleteBatch(@RequestBody(required = false) KmglDeleteReq request, HttpServletRequest reqRef) {
    try {
      kmglSvc.deleteBatch(uid(reqRef), request == null ? null : request.getIds());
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
    if (ex instanceof KmglBizEx bizEx) {
      return Resp.fail(bizEx.getCode(), bizEx.getMessage());
    }
    return Resp.fail(Code.ERROR, ex.getMessage());
  }
}
