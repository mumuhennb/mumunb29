package com.qingka.minimal.sxdk.appui;

import com.qingka.minimal.common.Code;
import com.qingka.minimal.common.PageData;
import com.qingka.minimal.common.Resp;
import com.qingka.minimal.config.AuthGate;
import com.qingka.minimal.security.LoginSes;
import com.qingka.minimal.sxdk.appui.exception.AppuiBizEx;
import com.qingka.minimal.sxdk.appui.service.AppuiSvc;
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

@RestController("sxdkAppuiCtl")
@RequestMapping("/api/sxdk/appui")
public class AppuiCtl {
  private final AppuiSvc appuiSvc;

  public AppuiCtl(AppuiSvc appuiSvc) {
    this.appuiSvc = appuiSvc;
  }

  @GetMapping("/list")
  public Resp<PageData<Map<String, Object>>> list(
    @RequestParam(defaultValue = "1") int page,
    @RequestParam(defaultValue = "20") int size,
    @RequestParam(required = false) String cid,
    @RequestParam(required = false) String user,
    @RequestParam(required = false) String address,
    @RequestParam(required = false) String keyword,
    @RequestParam(required = false) String qq,
    @RequestParam(required = false) String search,
    HttpServletRequest request
  ) {
    try {
      String safeSearch = str(search).toLowerCase();
      String safeKeyword = str(keyword);
      if (safeKeyword.isEmpty()) safeKeyword = str(qq);
      String safeUser = str(user);
      String safeAddress = str(address);
      if (!safeKeyword.isEmpty()) {
        if ("address".equals(safeSearch) || "kcname".equals(safeSearch)) {
          safeAddress = safeKeyword;
        } else {
          safeUser = safeKeyword;
        }
      }
      return Resp.success(appuiSvc.list(uid(request), page, size, str(cid), safeUser, safeAddress));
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
      Map<String, Object> source = body(payload);
      Map<String, Object> cx = source.get("cx") instanceof Map<?, ?> m ? castMap(m) : body(source);
      int page = parseInt(source.get("page")) == null ? 1 : parseInt(source.get("page"));
      int size = parseInt(source.get("size")) == null ? 20 : parseInt(source.get("size"));
      String cid = str(firstValue(source, "cid"));
      String user = str(firstValue(cx, "user"));
      if (user.isEmpty()) user = str(firstValue(cx, "qq"));
      String address = str(firstValue(cx, "address"));
      return Resp.success(appuiSvc.list(uid(request), page, size, cid, user, address));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/detail/{id}")
  public Resp<Map<String, Object>> detail(@PathVariable Integer id, HttpServletRequest request) {
    try {
      return Resp.success(appuiSvc.detail(uid(request), id));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/balance")
  public Resp<Map<String, Object>> balance(HttpServletRequest request) {
    try {
      return Resp.success(appuiSvc.balance(uid(request)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping({ "/getClass", "/get_class" })
  public Resp<Map<String, Object>> getClassList(HttpServletRequest request) {
    try {
      return Resp.success(appuiSvc.getClassList(uid(request)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping({ "/getSchoolList", "/get_school_list" })
  public Resp<Map<String, Object>> getSchoolList(
    @RequestParam(required = false) String pid,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(appuiSvc.getSchoolList(uid(request), str(pid)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping({ "/getSchoolList", "/get_school_list" })
  public Resp<Map<String, Object>> getSchoolListPost(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      Map<String, Object> source = body(payload);
      String pid = str(firstValue(source, "pid"));
      return Resp.success(appuiSvc.getSchoolList(uid(request), pid));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping({ "/queryAccount", "/get" })
  public Resp<Map<String, Object>> queryAccount(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(appuiSvc.queryAccount(uid(request), body(payload)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/add")
  public Resp<Map<String, Object>> add(@RequestBody(required = false) Map<String, Object> payload, HttpServletRequest request) {
    try {
      return Resp.success(appuiSvc.add(uid(request), body(payload)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/edit")
  public Resp<Map<String, Object>> edit(@RequestBody(required = false) Map<String, Object> payload, HttpServletRequest request) {
    try {
      Map<String, Object> source = body(payload);
      Integer id = parseInt(firstValue(source, "id", "oid"));
      return Resp.success(appuiSvc.edit(uid(request), id, source));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping({ "/getLog", "/cha_log" })
  public Resp<Map<String, Object>> getLog(@RequestBody(required = false) Map<String, Object> payload, HttpServletRequest request) {
    try {
      Map<String, Object> source = body(payload);
      Integer id = parseInt(firstValue(source, "id", "oid"));
      String yid = str(firstValue(source, "yid"));
      return Resp.success(appuiSvc.getLog(uid(request), id, yid));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping({ "/resetLog", "/reset_log" })
  public Resp<Map<String, Object>> resetLog(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(appuiSvc.resetLog(uid(request), body(payload)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping({ "/addDays", "/jiatianshu" })
  public Resp<Map<String, Object>> addDays(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      Map<String, Object> source = body(payload);
      Integer id = parseInt(firstValue(source, "id", "oid"));
      Integer days = parseInt(firstValue(source, "days", "addDay", "remark"));
      return Resp.success(appuiSvc.addDays(uid(request), id, days));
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

  private Map<String, Object> body(Map<String, Object> source) {
    Map<String, Object> safe = source == null ? new LinkedHashMap<>() : source;
    if (safe.get("form") instanceof Map<?, ?> fm) {
      return castMap(fm);
    }
    if (safe.get("data") instanceof Map<?, ?> data) {
      return castMap(data);
    }
    return safe;
  }

  private Object firstValue(Map<String, Object> source, String... keys) {
    Map<String, Object> safe = source == null ? new LinkedHashMap<>() : source;
    for (String key : keys) {
      if (safe.containsKey(key)) {
        return safe.get(key);
      }
    }
    return null;
  }

  private Map<String, Object> castMap(Map<?, ?> source) {
    Map<String, Object> out = new LinkedHashMap<>();
    source.forEach((k, v) -> out.put(String.valueOf(k), v));
    return out;
  }

  private <T> Resp<T> fail(RuntimeException ex) {
    if (ex instanceof AppuiBizEx bx) {
      return Resp.fail(bx.getCode(), bx.getMessage());
    }
    return Resp.fail(Code.ERROR, ex.getMessage());
  }
}
