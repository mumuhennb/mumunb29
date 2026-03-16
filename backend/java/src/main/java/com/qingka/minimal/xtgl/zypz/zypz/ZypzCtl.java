package com.qingka.minimal.xtgl.zypz.zypz;

import com.qingka.minimal.common.Code;
import com.qingka.minimal.common.PageData;
import com.qingka.minimal.common.Resp;
import com.qingka.minimal.config.AuthGate;
import com.qingka.minimal.security.LoginSes;
import com.qingka.minimal.xtgl.zypz.zypz.dto.ZypzConfigDeleteReq;
import com.qingka.minimal.xtgl.zypz.zypz.dto.ZypzConfigSaveReq;
import com.qingka.minimal.xtgl.zypz.zypz.dto.ZypzConfigStatusReq;
import com.qingka.minimal.xtgl.zypz.zypz.exception.ZypzBizEx;
import com.qingka.minimal.xtgl.zypz.zypz.service.ZypzSvc;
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

@RestController("xtglZypzZypzCtl")
@RequestMapping("/api/xtgl/zypz/zypz")
public class ZypzCtl {
  private final ZypzSvc zypzSvc;

  public ZypzCtl(ZypzSvc zypzSvc) {
    this.zypzSvc = zypzSvc;
  }

  @GetMapping({ "", "/", "/list" })
  public Resp<PageData<Map<String, Object>>> list(
    @RequestParam(defaultValue = "1") int page,
    @RequestParam(defaultValue = "10") int size,
    @RequestParam(required = false) String keyword,
    @RequestParam(required = false) Integer status,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(zypzSvc.listConfigs(uid(request), page, size, keyword, status));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/categories")
  public Resp<Map<String, Object>> categories(HttpServletRequest request) {
    try {
      return Resp.success(zypzSvc.listCategories(uid(request)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/config")
  public Resp<Integer> saveConfig(@RequestBody(required = false) ZypzConfigSaveReq request, HttpServletRequest requestRef) {
    try {
      return Resp.success(zypzSvc.saveConfig(uid(requestRef), request));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @DeleteMapping("/config")
  public Resp<Boolean> deleteConfig(
    @RequestBody(required = false) ZypzConfigDeleteReq request,
    HttpServletRequest requestRef
  ) {
    try {
      return Resp.success(zypzSvc.deleteConfigs(uid(requestRef), request == null ? null : request.getIds()));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PutMapping("/config/{id}/status")
  public Resp<Boolean> updateConfigStatus(
    @PathVariable Integer id,
    @RequestBody(required = false) ZypzConfigStatusReq request,
    @RequestParam(required = false) Integer status,
    HttpServletRequest requestRef
  ) {
    try {
      Integer statusValue = request != null ? request.getStatus() : null;
      if (statusValue == null) {
        statusValue = status;
      }
      return Resp.success(zypzSvc.updateConfigStatus(uid(requestRef), id, statusValue));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/records")
  public Resp<Map<String, Object>> records(@RequestParam Integer configId, HttpServletRequest request) {
    try {
      return Resp.success(zypzSvc.listConfigUsers(uid(request), configId));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/records/list")
  public Resp<PageData<Map<String, Object>>> recordList(
    @RequestParam(defaultValue = "1") int page,
    @RequestParam(defaultValue = "10") int size,
    @RequestParam(name = "uid", required = false) Integer queryUid,
    @RequestParam(required = false) Integer categoryId,
    @RequestParam(required = false) Integer status,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(zypzSvc.listRecords(uid(request), page, size, queryUid, categoryId, status));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/records/{recordId}/cancel")
  public Resp<Boolean> cancelRecord(@PathVariable Integer recordId, HttpServletRequest request) {
    try {
      return Resp.success(zypzSvc.cancelRecord(uid(request), recordId));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  private Integer uid(HttpServletRequest request) {
    LoginSes session = (LoginSes) request.getAttribute(AuthGate.LOGIN_SESSION_ATTR);
    return session == null ? null : session.getUserId();
  }

  private <T> Resp<T> fail(RuntimeException ex) {
    if (ex instanceof ZypzBizEx bizEx) {
      return Resp.fail(bizEx.getCode(), bizEx.getMessage());
    }
    return Resp.fail(Code.ERROR, ex.getMessage());
  }
}
