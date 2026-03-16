package com.qingka.minimal.xtgl.zjgl.txsh.controller;

import com.qingka.minimal.common.Code;
import com.qingka.minimal.common.Resp;
import com.qingka.minimal.config.AuthGate;
import com.qingka.minimal.security.LoginSes;
import com.qingka.minimal.xtgl.zjgl.txsh.dto.TxshProcessReq;
import com.qingka.minimal.xtgl.zjgl.txsh.exception.TxshBizEx;
import com.qingka.minimal.xtgl.zjgl.txsh.service.TxshSvc;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController("xtglZjglTxshCtl")
@RequestMapping("/api/xtgl/zjgl/txsh")
public class TxshCtl {
  private final TxshSvc txshSvc;

  public TxshCtl(TxshSvc txshSvc) {
    this.txshSvc = txshSvc;
  }

  @GetMapping({"", "/", "/list"})
  public Resp<Map<String, Object>> list(
    @RequestParam(defaultValue = "1") Integer page,
    @RequestParam(defaultValue = "20") Integer size,
    @RequestParam(name = "uid", required = false) Integer queryUid,
    @RequestParam(required = false) Integer status,
    @RequestParam(required = false) String type,
    @RequestParam(required = false) String keyword,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(
        txshSvc.list(currentUid(request), pos(page, 1), pos(size, 20), queryUid, status, type, keyword)
      );
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/stats")
  public Resp<Map<String, Object>> stats(HttpServletRequest request) {
    try {
      return Resp.success(txshSvc.stats(currentUid(request)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/process")
  public Resp<Map<String, Object>> process(
    @RequestBody(required = false) TxshProcessReq request,
    HttpServletRequest reqRef
  ) {
    try {
      return Resp.success(txshSvc.process(currentUid(reqRef), request));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  private Integer currentUid(HttpServletRequest request) {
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
    if (ex instanceof TxshBizEx bizEx) {
      return Resp.fail(bizEx.getCode(), bizEx.getMessage());
    }
    return Resp.fail(Code.ERROR, ex.getMessage());
  }
}
