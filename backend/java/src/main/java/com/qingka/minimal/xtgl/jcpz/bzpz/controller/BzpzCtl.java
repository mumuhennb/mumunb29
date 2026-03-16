package com.qingka.minimal.xtgl.jcpz.bzpz.controller;

import com.qingka.minimal.common.Code;
import com.qingka.minimal.common.PageData;
import com.qingka.minimal.common.Resp;
import com.qingka.minimal.config.AuthGate;
import com.qingka.minimal.security.LoginSes;
import com.qingka.minimal.xtgl.jcpz.bzpz.dto.BzpzLbReq;
import com.qingka.minimal.xtgl.jcpz.bzpz.dto.BzpzPxReq;
import com.qingka.minimal.xtgl.jcpz.bzpz.dto.BzpzScReq;
import com.qingka.minimal.xtgl.jcpz.bzpz.dto.BzpzSgReq;
import com.qingka.minimal.xtgl.jcpz.bzpz.exception.BzpzBizEx;
import com.qingka.minimal.xtgl.jcpz.bzpz.service.BzpzSvc;
import com.qingka.minimal.xtgl.jcpz.bzpz.vo.BzpzIdVo;
import com.qingka.minimal.xtgl.jcpz.bzpz.vo.BzpzItemVo;
import com.qingka.minimal.xtgl.jcpz.bzpz.vo.BzpzPgVo;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController("xtglJcpzBzpzCtl")
@RequestMapping({"/api/xtgl/jcpz/bzpz", "/api/system/help-docs"})
public class BzpzCtl {
  private final BzpzSvc bzpzSvc;

  public BzpzCtl(@Qualifier("xtglJcpzBzpzSvc") BzpzSvc bzpzSvc) {
    this.bzpzSvc = bzpzSvc;
  }

  @GetMapping("/lb")
  public Resp<BzpzPgVo<BzpzItemVo>> lb(@ModelAttribute BzpzLbReq req, HttpServletRequest request) {
    try {
      return Resp.success(bzpzSvc.lb(uid(request), req));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping({"", "/"})
  public Resp<PageData<BzpzItemVo>> listLegacy(
    @RequestParam(defaultValue = "1") Integer page,
    @RequestParam(defaultValue = "25") Integer size,
    @RequestParam(required = false) String type,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(bzpzSvc.listLegacy(uid(request), page, size, type));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/xz")
  public Resp<BzpzIdVo> xz(@RequestBody(required = false) BzpzSgReq req, HttpServletRequest request) {
    try {
      Integer id = bzpzSvc.xz(uid(request), req, resolveClientIp(request));
      return Resp.success(new BzpzIdVo(id));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping({"", "/"})
  public Resp<Integer> createLegacy(@RequestBody(required = false) BzpzSgReq req, HttpServletRequest request) {
    try {
      Integer id = bzpzSvc.xz(uid(request), req, resolveClientIp(request));
      return Resp.success(id);
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/xg/{id}")
  public Resp<Boolean> xg(
    @PathVariable("id") Integer id,
    @RequestBody(required = false) BzpzSgReq req,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(bzpzSvc.xg(uid(request), id, req));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PutMapping("/{id}")
  public Resp<Boolean> updateLegacy(
    @PathVariable("id") Integer id,
    @RequestBody(required = false) BzpzSgReq req,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(bzpzSvc.xg(uid(request), id, req));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping({"/px/{id}", "/{id}/sort"})
  public Resp<Boolean> px(
    @PathVariable("id") Integer id,
    @RequestBody(required = false) BzpzPxReq req,
    HttpServletRequest request
  ) {
    try {
      String type = req == null ? null : req.type;
      return Resp.success(bzpzSvc.px(uid(request), id, type));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/sc")
  public Resp<Boolean> sc(@RequestBody(required = false) BzpzScReq req, HttpServletRequest request) {
    try {
      return Resp.success(bzpzSvc.sc(uid(request), req == null ? null : req.ids));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @DeleteMapping({"", "/"})
  public Resp<Boolean> deleteLegacy(@RequestBody(required = false) BzpzScReq req, HttpServletRequest request) {
    try {
      return Resp.success(bzpzSvc.sc(uid(request), req == null ? null : req.ids));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  private Integer uid(HttpServletRequest request) {
    LoginSes ses = (LoginSes) request.getAttribute(AuthGate.LOGIN_SESSION_ATTR);
    return ses == null ? null : ses.getUserId();
  }

  private String resolveClientIp(HttpServletRequest request) {
    if (request == null) {
      return "";
    }

    String forwarded = request.getHeader("X-Forwarded-For");
    if (forwarded != null && !forwarded.isBlank()) {
      int commaIndex = forwarded.indexOf(',');
      return commaIndex > 0 ? forwarded.substring(0, commaIndex).trim() : forwarded.trim();
    }

    String realIp = request.getHeader("X-Real-IP");
    if (realIp != null && !realIp.isBlank()) {
      return realIp.trim();
    }
    return request.getRemoteAddr() == null ? "" : request.getRemoteAddr().trim();
  }

  private <T> Resp<T> fail(RuntimeException ex) {
    if (ex instanceof BzpzBizEx bizEx) {
      return Resp.fail(bizEx.getCode(), bizEx.getMessage());
    }
    return Resp.fail(Code.ERROR, ex.getMessage());
  }
}
