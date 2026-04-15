package com.qingka.minimal.sxdk.baitan;

import com.qingka.minimal.common.Code;
import com.qingka.minimal.common.PageData;
import com.qingka.minimal.common.Resp;
import com.qingka.minimal.config.AuthGate;
import com.qingka.minimal.security.LoginSes;
import com.qingka.minimal.sxdk.baitan.exception.BaitanBizEx;
import com.qingka.minimal.sxdk.baitan.service.BaitanSvc;
import jakarta.servlet.http.HttpServletRequest;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController("sxdkBaitanCtl")
@RequestMapping("/api/sxdk/baitan")
public class BaitanCtl {
  private final BaitanSvc baitanSvc;

  public BaitanCtl(BaitanSvc baitanSvc) {
    this.baitanSvc = baitanSvc;
  }

  @GetMapping("/list")
  public Resp<PageData<Map<String, Object>>> list(
    @RequestParam(defaultValue = "1") int page,
    @RequestParam(defaultValue = "20") int size,
    @RequestParam(required = false) String keyword,
    @RequestParam(required = false) String qq,
    @RequestParam(required = false) String search,
    HttpServletRequest request
  ) {
    try {
      String key = keyword == null || keyword.isBlank() ? qq : keyword;
      String field = search == null || search.isBlank() ? "userName" : search;
      return Resp.success(baitanSvc.list(uid(request), page, size, key, field));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/order")
  public Resp<PageData<Map<String, Object>>> order(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      Map<String, Object> source = payload == null ? new LinkedHashMap<>() : payload;
      Map<String, Object> cx = source.get("cx") instanceof Map<?, ?> m ? castMap(m) : Map.of();
      int page = parseInt(source.get("page")) == null ? 1 : parseInt(source.get("page"));
      int size = parseInt(source.get("size")) == null ? 20 : parseInt(source.get("size"));
      String keyword = str(cx.get("qq"));
      String search = str(cx.get("search"));
      if (search.isBlank()) {
        search = "userName";
      }
      return Resp.success(baitanSvc.list(uid(request), page, size, keyword, search));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/detail/{id}")
  public Resp<Map<String, Object>> detail(@PathVariable Integer id, HttpServletRequest request) {
    try {
      return Resp.success(baitanSvc.detail(uid(request), id));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/balance")
  public Resp<Map<String, Object>> balance(HttpServletRequest request) {
    try {
      return Resp.success(baitanSvc.balance(uid(request)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/price")
  public Resp<Map<String, Object>> price(@RequestBody(required = false) Map<String, Object> payload, HttpServletRequest request) {
    try {
      String type = str(payload == null ? null : payload.get("type"));
      Integer days = parseInt(payload == null ? null : payload.get("days"));
      return Resp.success(baitanSvc.price(uid(request), type, days));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/add")
  public Resp<Map<String, Object>> add(@RequestBody(required = false) Map<String, Object> payload, HttpServletRequest request) {
    try {
      return Resp.success(baitanSvc.add(uid(request), payload));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/edit")
  public Resp<Map<String, Object>> edit(@RequestBody(required = false) Map<String, Object> payload, HttpServletRequest request) {
    try {
      Map<String, Object> source = payload == null ? new LinkedHashMap<>() : payload;
      Integer id = parseInt(source.get("id"));
      return Resp.success(baitanSvc.edit(uid(request), id, source));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/del")
  public Resp<Map<String, Object>> del(@RequestBody(required = false) Map<String, Object> payload, HttpServletRequest request) {
    try {
      Integer id = parseInt(payload == null ? null : payload.get("id"));
      return Resp.success(baitanSvc.del(uid(request), id));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/sendAddDay")
  public Resp<Map<String, Object>> sendAddDay(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      Integer id = parseInt(payload == null ? null : payload.get("id"));
      Integer days = parseInt(payload == null ? null : payload.get("days"));
      if (days == null) {
        days = parseInt(payload == null ? null : payload.get("remark"));
      }
      return Resp.success(baitanSvc.sendAddDay(uid(request), id, days));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/getLog")
  public Resp<Map<String, Object>> getLog(@RequestBody(required = false) Map<String, Object> payload, HttpServletRequest request) {
    try {
      Integer id = parseInt(payload == null ? null : payload.get("id"));
      return Resp.success(baitanSvc.getLog(uid(request), id));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/getNotice")
  public Resp<Map<String, Object>> getNotice(HttpServletRequest request) {
    try {
      return Resp.success(baitanSvc.getNotice(uid(request)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/querySourceOrder")
  public Resp<Map<String, Object>> querySourceOrder(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      Integer id = parseInt(payload == null ? null : payload.get("id"));
      return Resp.success(baitanSvc.querySourceOrder(uid(request), id));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/searchPhoneInfo")
  public Resp<Map<String, Object>> searchPhoneInfo(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(baitanSvc.searchPhoneInfo(uid(request), payload));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  private Integer uid(HttpServletRequest request) {
    LoginSes ses = (LoginSes) request.getAttribute(AuthGate.LOGIN_SESSION_ATTR);
    return ses == null ? null : ses.getUserId();
  }

  private Integer parseInt(Object source) {
    if (source == null) return null;
    try {
      return Integer.parseInt(String.valueOf(source).trim());
    } catch (Exception ignore) {
      return null;
    }
  }

  private String str(Object source) {
    return source == null ? "" : String.valueOf(source).trim();
  }

  private Map<String, Object> castMap(Map<?, ?> source) {
    Map<String, Object> out = new LinkedHashMap<>();
    source.forEach((k, v) -> out.put(String.valueOf(k), v));
    return out;
  }

  private <T> Resp<T> fail(RuntimeException ex) {
    if (ex instanceof BaitanBizEx bx) {
      return Resp.fail(bx.getCode(), bx.getMessage());
    }
    return Resp.fail(Code.ERROR, ex.getMessage());
  }
}
