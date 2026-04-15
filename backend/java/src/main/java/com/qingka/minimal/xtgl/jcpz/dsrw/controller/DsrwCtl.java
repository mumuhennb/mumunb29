package com.qingka.minimal.xtgl.jcpz.dsrw.controller;

import com.qingka.minimal.common.Code;
import com.qingka.minimal.common.PageData;
import com.qingka.minimal.common.Resp;
import com.qingka.minimal.config.AuthGate;
import com.qingka.minimal.security.LoginSes;
import com.qingka.minimal.xtgl.jcpz.dsrw.exception.DsrwBizEx;
import com.qingka.minimal.xtgl.jcpz.dsrw.service.DsrwSvc;
import jakarta.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController("xtglJcpzDsrwCtl")
@RequestMapping("/api/xtgl/jcpz/dsrw")
public class DsrwCtl {
  private final DsrwSvc dsrwSvc;

  public DsrwCtl(@Qualifier("xtglJcpzDsrwSvc") DsrwSvc dsrwSvc) {
    this.dsrwSvc = dsrwSvc;
  }

  @GetMapping("/pz")
  public Resp<List<Map<String, Object>>> listRwPz(
    @RequestParam(required = false) String keyword,
    @RequestParam(required = false) String rwlx,
    @RequestParam(required = false) Integer sfkq,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(dsrwSvc.listRwPz(uid(request), keyword, rwlx, sfkq));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/pz")
  public Resp<Long> createRwPz(@RequestBody(required = false) Map<String, Object> payload, HttpServletRequest request) {
    try {
      return Resp.success(dsrwSvc.createRwPz(uid(request), payload));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PutMapping("/pz/{id}")
  public Resp<Boolean> updateRwPz(
    @PathVariable Long id,
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(dsrwSvc.updateRwPz(uid(request), id, payload));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/pz/sc")
  public Resp<Boolean> deleteRwPzPost(@RequestBody(required = false) Map<String, Object> payload, HttpServletRequest request) {
    return doDeleteRwPz(payload, request);
  }

  @DeleteMapping("/pz")
  public Resp<Boolean> deleteRwPzDelete(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    return doDeleteRwPz(payload, request);
  }

  private Resp<Boolean> doDeleteRwPz(Map<String, Object> payload, HttpServletRequest request) {
    try {
      List<Long> ids = parseIds(payload == null ? null : payload.get("ids"));
      return Resp.success(dsrwSvc.deleteRwPz(uid(request), ids));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/pz/px/{id}")
  public Resp<Boolean> sortRwPz(
    @PathVariable Long id,
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      String type = payload == null ? null : text(payload.get("type"));
      return Resp.success(dsrwSvc.sortRwPz(uid(request), id, type));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/pz/export")
  public Resp<List<Map<String, Object>>> exportRwPz(
    @RequestParam(required = false) String keyword,
    @RequestParam(required = false) String rwlx,
    @RequestParam(required = false) Integer sfkq,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(dsrwSvc.exportRwPz(uid(request), keyword, rwlx, sfkq));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/pz/import")
  public Resp<Map<String, Object>> importRwPz(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      List<Map<String, Object>> rows = parseRows(payload == null ? null : payload.get("rows"));
      return Resp.success(dsrwSvc.importRwPz(uid(request), rows));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PutMapping("/pz/{rwbm}/sfkq")
  public Resp<Boolean> updateRwPzSfkq(
    @PathVariable String rwbm,
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      Integer sfkq = payload == null ? null : toInt(payload.get("sfkq"));
      return Resp.success(dsrwSvc.updateRwPzSfkq(uid(request), rwbm, sfkq));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/pz/{rwbm}/run")
  public Resp<Boolean> runTask(@PathVariable String rwbm, HttpServletRequest request) {
    try {
      return Resp.success(dsrwSvc.runTask(uid(request), rwbm));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/rz/cleanup")
  public Resp<Map<String, Object>> runLogCleanup(HttpServletRequest request) {
    try {
      return Resp.success(dsrwSvc.runLogCleanup(uid(request)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/dlzt")
  public Resp<Map<String, Object>> getDlzt(HttpServletRequest request) {
    try {
      return Resp.success(dsrwSvc.getDlzt(uid(request)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/rz")
  public Resp<PageData<Map<String, Object>>> pageRwRz(
    @RequestParam(defaultValue = "1") Integer page,
    @RequestParam(defaultValue = "20") Integer size,
    @RequestParam(required = false) String rwbm,
    @RequestParam(required = false) String rwlx,
    @RequestParam(required = false) String zt,
    @RequestParam(required = false) String kssj,
    @RequestParam(required = false) String jssj,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(dsrwSvc.pageRwRz(uid(request), page, size, rwbm, rwlx, zt, kssj, jssj));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/rz/{rzid}/mx")
  public Resp<Map<String, Object>> getRwRzmx(
    @PathVariable Long rzid,
    @RequestParam(required = false) String mxzt,
    @RequestParam(required = false) Integer showChanged,
    @RequestParam(required = false) Integer page,
    @RequestParam(required = false) Integer size,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(dsrwSvc.getRwRzmx(uid(request), rzid, mxzt, showChanged, page, size));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  private Integer uid(HttpServletRequest request) {
    LoginSes ses = (LoginSes) request.getAttribute(AuthGate.LOGIN_SESSION_ATTR);
    return ses == null ? null : ses.getUserId();
  }

  private List<Long> parseIds(Object raw) {
    List<Long> out = new ArrayList<>();
    if (raw instanceof List<?> list) {
      for (Object item : list) {
        Long id = toLong(item);
        if (id != null && id > 0) {
          out.add(id);
        }
      }
    }
    return out;
  }

  @SuppressWarnings("unchecked")
  private List<Map<String, Object>> parseRows(Object raw) {
    if (raw instanceof List<?> list) {
      List<Map<String, Object>> rows = new ArrayList<>();
      for (Object item : list) {
        if (item instanceof Map<?, ?> map) {
          rows.add((Map<String, Object>) map);
        }
      }
      return rows;
    }
    return List.of();
  }

  private Integer toInt(Object raw) {
    if (raw == null) {
      return null;
    }
    if (raw instanceof Boolean bool) {
      return bool ? 1 : 0;
    }
    if (raw instanceof Number number) {
      return number.intValue();
    }
    try {
      String text = String.valueOf(raw).trim();
      if (text.isEmpty()) {
        return null;
      }
      if ("true".equalsIgnoreCase(text)) {
        return 1;
      }
      if ("false".equalsIgnoreCase(text)) {
        return 0;
      }
      return Integer.parseInt(text);
    } catch (Exception ignore) {
      return null;
    }
  }

  private Long toLong(Object raw) {
    if (raw == null) {
      return null;
    }
    if (raw instanceof Number number) {
      return number.longValue();
    }
    try {
      String text = String.valueOf(raw).trim();
      if (text.isEmpty()) {
        return null;
      }
      return Long.parseLong(text);
    } catch (Exception ignore) {
      return null;
    }
  }

  private String text(Object raw) {
    return raw == null ? "" : String.valueOf(raw).trim();
  }

  private <T> Resp<T> fail(RuntimeException ex) {
    if (ex instanceof DsrwBizEx bizEx) {
      return Resp.fail(bizEx.getCode(), bizEx.getMessage());
    }
    return Resp.fail(Code.ERROR, ex.getMessage());
  }
}
