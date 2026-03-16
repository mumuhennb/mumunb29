package com.qingka.minimal.xtgl.zypz.zygl;

import com.qingka.minimal.common.Code;
import com.qingka.minimal.common.PageData;
import com.qingka.minimal.common.Resp;
import com.qingka.minimal.config.AuthGate;
import com.qingka.minimal.security.LoginSes;
import com.qingka.minimal.xtgl.zypz.zygl.dto.ZyglConfigDeleteReq;
import com.qingka.minimal.xtgl.zypz.zygl.dto.ZyglConfigSaveReq;
import com.qingka.minimal.xtgl.zypz.zygl.dto.ZyglConfigStatusReq;
import com.qingka.minimal.xtgl.zypz.zygl.exception.ZyglBizEx;
import com.qingka.minimal.xtgl.zypz.zygl.service.ZyglSvc;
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

@RestController("xtglZypzZyglCtl")
@RequestMapping("/api/xtgl/zypz/zygl")
public class ZyglCtl {
  private final ZyglSvc zyglSvc;

  public ZyglCtl(ZyglSvc zyglSvc) {
    this.zyglSvc = zyglSvc;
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
      return Resp.success(zyglSvc.listConfigs(uid(request), page, size, keyword, status));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/categories")
  public Resp<Map<String, Object>> categories(HttpServletRequest request) {
    try {
      return Resp.success(zyglSvc.listCategories(uid(request)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/config")
  public Resp<Integer> saveConfig(@RequestBody(required = false) ZyglConfigSaveReq request, HttpServletRequest requestRef) {
    try {
      return Resp.success(zyglSvc.saveConfig(uid(requestRef), request));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @DeleteMapping("/config")
  public Resp<Boolean> deleteConfig(
    @RequestBody(required = false) ZyglConfigDeleteReq request,
    HttpServletRequest requestRef
  ) {
    try {
      return Resp.success(zyglSvc.deleteConfigs(uid(requestRef), request == null ? null : request.getIds()));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PutMapping("/config/{id}/status")
  public Resp<Boolean> updateConfigStatus(
    @PathVariable Integer id,
    @RequestBody(required = false) ZyglConfigStatusReq request,
    @RequestParam(required = false) Integer status,
    HttpServletRequest requestRef
  ) {
    try {
      Integer statusValue = request != null ? request.getStatus() : null;
      if (statusValue == null) {
        statusValue = status;
      }
      return Resp.success(zyglSvc.updateConfigStatus(uid(requestRef), id, statusValue));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/records")
  public Resp<Map<String, Object>> records(@RequestParam Integer configId, HttpServletRequest request) {
    try {
      return Resp.success(zyglSvc.listConfigUsers(uid(request), configId));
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
      return Resp.success(zyglSvc.listRecords(uid(request), page, size, queryUid, categoryId, status));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/records/{recordId}/cancel")
  public Resp<Boolean> cancelRecord(@PathVariable Integer recordId, HttpServletRequest request) {
    try {
      return Resp.success(zyglSvc.cancelRecord(uid(request), recordId));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  private Integer uid(HttpServletRequest request) {
    LoginSes session = (LoginSes) request.getAttribute(AuthGate.LOGIN_SESSION_ATTR);
    return session == null ? null : session.getUserId();
  }

  private <T> Resp<T> fail(RuntimeException ex) {
    if (ex instanceof ZyglBizEx bizEx) {
      return Resp.fail(bizEx.getCode(), bizEx.getMessage());
    }
    return Resp.fail(Code.ERROR, ex.getMessage());
  }
}


