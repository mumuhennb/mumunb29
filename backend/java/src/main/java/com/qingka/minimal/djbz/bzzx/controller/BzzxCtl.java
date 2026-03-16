package com.qingka.minimal.djbz.bzzx.controller;

import com.qingka.minimal.common.Code;
import com.qingka.minimal.common.Resp;
import com.qingka.minimal.config.AuthGate;
import com.qingka.minimal.djbz.bzzx.dto.BzzxLbReq;
import com.qingka.minimal.djbz.bzzx.dto.BzzxScReq;
import com.qingka.minimal.djbz.bzzx.dto.BzzxSgReq;
import com.qingka.minimal.djbz.bzzx.exception.BzzxBizEx;
import com.qingka.minimal.djbz.bzzx.service.BzzxSvc;
import com.qingka.minimal.djbz.bzzx.vo.BzzxItemVo;
import com.qingka.minimal.djbz.bzzx.vo.BzzxPgVo;
import com.qingka.minimal.security.LoginSes;
import jakarta.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController("djbzBzzxCtl")
@RequestMapping({ "/api/djbz/bzzx" })
public class BzzxCtl {
  private final BzzxSvc bzzxSvc;

  public BzzxCtl(BzzxSvc bzzxSvc) {
    this.bzzxSvc = bzzxSvc;
  }

  @GetMapping({ "", "/", "/list" })
  public Resp<BzzxPgVo<BzzxItemVo>> list(@ModelAttribute BzzxLbReq req, HttpServletRequest request) {
    try {
      return Resp.success(bzzxSvc.list(uid(request), req));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/detail/{id}")
  public Resp<BzzxItemVo> detail(@PathVariable("id") Integer id, HttpServletRequest request) {
    try {
      return Resp.success(bzzxSvc.detail(uid(request), id));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/save")
  public Resp<Integer> save(@RequestBody(required = false) BzzxSgReq req, HttpServletRequest request) {
    try {
      return Resp.success(bzzxSvc.save(uid(request), req, resolveClientIp(request)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/remove")
  public Resp<Boolean> remove(@RequestBody(required = false) BzzxScReq req, HttpServletRequest request) {
    try {
      return Resp.success(bzzxSvc.remove(uid(request), normalizeIds(req)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  private List<Integer> normalizeIds(BzzxScReq req) {
    List<Integer> ids = new ArrayList<>();
    if (req == null) {
      return ids;
    }
    if (req.ids != null) {
      ids.addAll(req.ids);
    }
    if (req.id != null) {
      ids.add(req.id);
    }
    return ids;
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
    if (ex instanceof BzzxBizEx bizEx) {
      return Resp.fail(bizEx.getCode(), bizEx.getMessage());
    }
    String message = ex.getMessage();
    return Resp.fail(Code.ERROR, message == null || message.isBlank() ? "request failed" : message);
  }
}
