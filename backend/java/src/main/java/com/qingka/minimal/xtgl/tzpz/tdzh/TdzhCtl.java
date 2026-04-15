package com.qingka.minimal.xtgl.tzpz.tdzh;

import com.qingka.minimal.common.Code;
import com.qingka.minimal.common.PageData;
import com.qingka.minimal.common.Resp;
import com.qingka.minimal.config.AuthGate;
import com.qingka.minimal.security.LoginSes;
import com.qingka.minimal.xtgl.tzpz.tdzh.exception.TdzhBizEx;
import com.qingka.minimal.xtgl.tzpz.tdzh.service.TdzhSvc;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController("xtglTzpzTdzhCtl")
@RequestMapping({"/api/xtgl/tzpz/tdzh", "/api/xtgl/tzpz/fszx", "/api/system/tz", "/api/system/legacy-tz"})
public class TdzhCtl {
  private final TdzhSvc tdzhSvc;

  public TdzhCtl(TdzhSvc tdzhSvc) {
    this.tdzhSvc = tdzhSvc;
  }

  @GetMapping({"/account/list", "/zh"})
  public Resp<PageData<Map<String, Object>>> listAccounts(
    @RequestParam(defaultValue = "1") int page,
    @RequestParam(defaultValue = "20") int size,
    @RequestParam(required = false) String keyword,
    @RequestParam(required = false) Integer status,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(tdzhSvc.listAccounts(uid(request), page, size, keyword, status));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping({"/account/save", "/zh/save"})
  public Resp<Long> saveAccount(@RequestBody(required = false) Map<String, Object> payload, HttpServletRequest request) {
    try {
      return Resp.success(tdzhSvc.saveAccount(uid(request), payload));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @DeleteMapping({"/account/delete", "/account", "/zh"})
  public Resp<Boolean> deleteAccounts(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      Object rawIds = payload == null ? null : payload.get("ids");
      return Resp.success(tdzhSvc.deleteAccounts(uid(request), normalizeLongIds(rawIds)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping({"/account/test", "/zh/test"})
  public Resp<Map<String, Object>> testAccount(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(tdzhSvc.testAccount(uid(request), payload));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping({"/template/list", "/mb"})
  public Resp<PageData<Map<String, Object>>> listTemplates(
    @RequestParam(defaultValue = "1") int page,
    @RequestParam(defaultValue = "20") int size,
    @RequestParam(required = false) String keyword,
    @RequestParam(required = false) Integer enabled,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(tdzhSvc.listTemplates(uid(request), page, size, keyword, enabled));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping({"/template/save", "/mb/save"})
  public Resp<Long> saveTemplate(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(tdzhSvc.saveTemplate(uid(request), payload));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @DeleteMapping({"/template/delete", "/template", "/mb"})
  public Resp<Boolean> deleteTemplates(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      Object rawIds = payload == null ? null : payload.get("ids");
      return Resp.success(tdzhSvc.deleteTemplates(uid(request), normalizeLongIds(rawIds)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping({"/template/test", "/mb/test"})
  public Resp<Map<String, Object>> testTemplate(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(tdzhSvc.testTemplate(uid(request), payload));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping({"/user/list", "/users"})
  public Resp<List<Map<String, Object>>> listUsers(
    @RequestParam(required = false) String keyword,
    @RequestParam(defaultValue = "50") int limit,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(tdzhSvc.listUsers(uid(request), keyword, limit));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping({"/task/create", "/rw/create"})
  public Resp<Long> createTask(@RequestBody(required = false) Map<String, Object> payload, HttpServletRequest request) {
    try {
      return Resp.success(tdzhSvc.createTask(uid(request), payload));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping({"/task/list", "/rw"})
  public Resp<PageData<Map<String, Object>>> listTasks(
    @RequestParam(defaultValue = "1") int page,
    @RequestParam(defaultValue = "20") int size,
    @RequestParam(required = false) String keyword,
    @RequestParam(required = false) String status,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(tdzhSvc.listTasks(uid(request), page, size, keyword, status));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping({"/task/{id}/run", "/rw/{id}/run"})
  public Resp<Map<String, Object>> runTask(@PathVariable("id") Long id, HttpServletRequest request) {
    try {
      return Resp.success(tdzhSvc.runTask(uid(request), id));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping({"/task/run-pending", "/rw/run-pending"})
  public Resp<Map<String, Object>> runPending(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      int limit = 20;
      if (payload != null && payload.get("limit") != null) {
        try {
          limit = Integer.parseInt(String.valueOf(payload.get("limit")));
        } catch (Exception ignored) {
        }
      }
      return Resp.success(tdzhSvc.runPending(uid(request), limit));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping({"/task/{id}/cancel", "/rw/{id}/cancel"})
  public Resp<Boolean> cancelTask(@PathVariable("id") Long id, HttpServletRequest request) {
    try {
      return Resp.success(tdzhSvc.cancelTask(uid(request), id));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping({"/task/{id}/retry-failed", "/rw/{id}/retry-failed"})
  public Resp<Map<String, Object>> retryFailedTask(@PathVariable("id") Long id, HttpServletRequest request) {
    try {
      return Resp.success(tdzhSvc.retryFailedTask(uid(request), id));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping({"/log/list", "/log"})
  public Resp<PageData<Map<String, Object>>> listLogs(
    @RequestParam(defaultValue = "1") int page,
    @RequestParam(defaultValue = "20") int size,
    @RequestParam(required = false) Long rwId,
    @RequestParam(required = false) Integer queryUid,
    @RequestParam(required = false) Integer logUid,
    @RequestParam(required = false) String channel,
    @RequestParam(required = false) String status,
    @RequestParam(required = false) String keyword,
    HttpServletRequest request
  ) {
    try {
      Integer targetUid = queryUid != null ? queryUid : logUid;
      return Resp.success(tdzhSvc.listLogs(uid(request), page, size, rwId, targetUid, channel, status, keyword));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/log/channel-stats")
  public Resp<List<Map<String, Object>>> listChannelStats(HttpServletRequest request) {
    try {
      return Resp.success(tdzhSvc.listChannelStats(uid(request)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  private Integer uid(HttpServletRequest request) {
    LoginSes session = (LoginSes) request.getAttribute(AuthGate.LOGIN_SESSION_ATTR);
    return session == null ? null : session.getUserId();
  }

  private List<Long> normalizeLongIds(Object raw) {
    if (!(raw instanceof List<?> rawList) || rawList.isEmpty()) {
      return List.of();
    }
    return rawList.stream().map(this::parseLong).filter(Objects::nonNull).filter(item -> item > 0).distinct().toList();
  }

  private Long parseLong(Object value) {
    if (value == null) {
      return null;
    }
    if (value instanceof Number number) {
      return number.longValue();
    }
    try {
      return Long.parseLong(String.valueOf(value).trim());
    } catch (Exception ignored) {
      return null;
    }
  }

  private <T> Resp<T> fail(RuntimeException ex) {
    if (ex instanceof TdzhBizEx bizEx) {
      return Resp.fail(bizEx.getCode(), bizEx.getMessage());
    }
    return Resp.fail(Code.ERROR, ex.getMessage());
  }
}
