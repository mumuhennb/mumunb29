package com.qingka.minimal.sxdk.taishan;

import com.qingka.minimal.common.Code;
import com.qingka.minimal.common.PageData;
import com.qingka.minimal.common.Resp;
import com.qingka.minimal.config.AuthGate;
import com.qingka.minimal.security.LoginSes;
import com.qingka.minimal.sxdk.taishan.exception.TaishanBizEx;
import com.qingka.minimal.sxdk.taishan.service.TaishanSvc;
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

@RestController("sxdkTaishanCtl")
@RequestMapping("/api/sxdk/taishan")
public class TaishanCtl {
  private final TaishanSvc taishanSvc;

  public TaishanCtl(TaishanSvc taishanSvc) {
    this.taishanSvc = taishanSvc;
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
      String key = str(keyword).isEmpty() ? str(qq) : str(keyword);
      String field = str(search).isEmpty() ? "phone" : str(search);
      return Resp.success(taishanSvc.list(uid(request), page, size, key, field));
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
      Map<String, Object> cx = source.get("cx") instanceof Map<?, ?> m ? castMap(m) : Map.of();
      int page = parseInt(source.get("page")) == null ? 1 : parseInt(source.get("page"));
      int size = parseInt(source.get("size")) == null ? 20 : parseInt(source.get("size"));
      String keyword = str(cx.get("qq"));
      String search = str(cx.get("search"));
      if (search.isBlank()) {
        search = "phone";
      }
      return Resp.success(taishanSvc.list(uid(request), page, size, keyword, search));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/detail/{id}")
  public Resp<Map<String, Object>> detail(@PathVariable Integer id, HttpServletRequest request) {
    try {
      return Resp.success(taishanSvc.detail(uid(request), id));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/balance")
  public Resp<Map<String, Object>> balance(HttpServletRequest request) {
    try {
      return Resp.success(taishanSvc.balance(uid(request)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/price")
  public Resp<Map<String, Object>> price(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      Map<String, Object> source = body(payload);
      String platform = str(source.get("platform"));
      if (platform.isEmpty()) {
        platform = str(source.get("type"));
      }
      Integer days = parseInt(source.get("days"));
      Integer runType = parseInt(source.get("runType"));
      return Resp.success(taishanSvc.price(uid(request), platform, days, runType));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/add")
  public Resp<Map<String, Object>> add(@RequestBody(required = false) Map<String, Object> payload, HttpServletRequest request) {
    try {
      return Resp.success(taishanSvc.add(uid(request), body(payload)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/edit")
  public Resp<Map<String, Object>> edit(@RequestBody(required = false) Map<String, Object> payload, HttpServletRequest request) {
    try {
      Map<String, Object> source = body(payload);
      Integer id = parseInt(source.get("id"));
      return Resp.success(taishanSvc.edit(uid(request), id, source));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/del")
  public Resp<Map<String, Object>> del(@RequestBody(required = false) Map<String, Object> payload, HttpServletRequest request) {
    try {
      Integer id = parseInt(firstValue(payload, "id"));
      return Resp.success(taishanSvc.del(uid(request), id));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/getLog")
  public Resp<Map<String, Object>> getLog(@RequestBody(required = false) Map<String, Object> payload, HttpServletRequest request) {
    try {
      Integer id = parseInt(firstValue(payload, "id"));
      return Resp.success(taishanSvc.getLog(uid(request), id));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/getNotice")
  public Resp<Map<String, Object>> getNotice(HttpServletRequest request) {
    try {
      return Resp.success(taishanSvc.getNotice(uid(request)));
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
      Integer id = parseInt(firstValue(payload, "id"));
      return Resp.success(taishanSvc.querySourceOrder(uid(request), id));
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
      return Resp.success(taishanSvc.searchPhoneInfo(uid(request), body(payload)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/nowCheck")
  public Resp<Map<String, Object>> nowCheck(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      Map<String, Object> source = body(payload);
      Integer id = parseInt(source.get("id"));
      String platform = str(source.get("platform"));
      return Resp.success(taishanSvc.nowCheck(uid(request), id, platform));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/buPapers")
  public Resp<Map<String, Object>> buPapers(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      Map<String, Object> source = body(payload);
      Integer id = parseInt(source.get("id"));
      String startTime = str(source.get("startTime"));
      String endTime = str(source.get("endTime"));
      String levelName = str(source.get("levelName"));
      return Resp.success(taishanSvc.buPapers(uid(request), id, startTime, endTime, levelName));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/changeCheckCode")
  public Resp<Map<String, Object>> changeCheckCode(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      Map<String, Object> source = body(payload);
      Integer id = parseInt(source.get("id"));
      Integer code = parseInt(source.get("code"));
      return Resp.success(taishanSvc.changeCheckCode(uid(request), id, code));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/changeHolidayCode")
  public Resp<Map<String, Object>> changeHolidayCode(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      Map<String, Object> source = body(payload);
      Integer id = parseInt(source.get("id"));
      Integer code = parseInt(source.get("code"));
      return Resp.success(taishanSvc.changeHolidayCode(uid(request), id, code));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/useShowDoc")
  public Resp<Map<String, Object>> useShowDoc(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      Map<String, Object> source = body(payload);
      Integer id = parseInt(source.get("id"));
      String showDocUrl = str(source.get("wxpush"));
      if (showDocUrl.isEmpty()) {
        showDocUrl = str(source.get("wxpushUid"));
      }
      return Resp.success(taishanSvc.useShowDoc(uid(request), id, showDocUrl));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/getCommentList")
  public Resp<Map<String, Object>> getCommentList(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      Map<String, Object> source = body(payload);
      Integer id = parseInt(source.get("id"));
      return Resp.success(taishanSvc.getCommentList(uid(request), id));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/addComment")
  public Resp<Map<String, Object>> addComment(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      Map<String, Object> source = body(payload);
      Integer id = parseInt(source.get("id"));
      String question = str(source.get("question"));
      return Resp.success(taishanSvc.addComment(uid(request), id, question));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/getAsyncTask")
  public Resp<Map<String, Object>> getAsyncTask(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      Integer id = parseInt(firstValue(payload, "id"));
      return Resp.success(taishanSvc.getAsyncTask(uid(request), id));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/xybBindWx")
  public Resp<Map<String, Object>> xybBindWx(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      Integer id = parseInt(firstValue(payload, "id"));
      return Resp.success(taishanSvc.xybBindWx(uid(request), id));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/getWxPush")
  public Resp<Map<String, Object>> getWxPush(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      Integer id = parseInt(firstValue(payload, "id"));
      return Resp.success(taishanSvc.getWxPush(uid(request), id));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/xxyGetSchoolList")
  public Resp<Map<String, Object>> xxyGetSchoolList(HttpServletRequest request) {
    try {
      return Resp.success(taishanSvc.xxyGetSchoolList(uid(request)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/xxtGetSchoolList")
  public Resp<Map<String, Object>> xxtGetSchoolList(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      Map<String, Object> source = body(payload);
      String filter = str(source.get("filter"));
      return Resp.success(taishanSvc.xxtGetSchoolList(uid(request), filter));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/hzjGetSchoolList")
  public Resp<Map<String, Object>> hzjGetSchoolList(HttpServletRequest request) {
    try {
      return Resp.success(taishanSvc.hzjGetSchoolList(uid(request)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/xxyAddressSearchPoi")
  public Resp<Map<String, Object>> xxyAddressSearchPoi(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      Map<String, Object> source = body(payload);
      if (source.get("form") instanceof Map<?, ?> nested) {
        source = castMap(nested);
      }
      return Resp.success(taishanSvc.xxyAddressSearchPoi(uid(request), source));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/syncOrders")
  public Resp<Map<String, Object>> syncOrders(HttpServletRequest request) {
    try {
      return Resp.success(taishanSvc.syncOrders(uid(request)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/yunOrder")
  public Resp<Map<String, Object>> yunOrder(HttpServletRequest request) {
    try {
      return Resp.success(taishanSvc.syncOrders(uid(request)));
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

  private Object firstValue(Map<String, Object> source, String key) {
    Map<String, Object> body = body(source);
    if (body.containsKey(key)) return body.get(key);
    return source == null ? null : source.get(key);
  }

  private Map<String, Object> body(Map<String, Object> source) {
    Map<String, Object> safe = source == null ? new LinkedHashMap<>() : source;
    if (safe.get("form") instanceof Map<?, ?> m) {
      return castMap(m);
    }
    return safe;
  }

  private Map<String, Object> castMap(Map<?, ?> source) {
    Map<String, Object> out = new LinkedHashMap<>();
    source.forEach((k, v) -> out.put(String.valueOf(k), v));
    return out;
  }

  private <T> Resp<T> fail(RuntimeException ex) {
    if (ex instanceof TaishanBizEx bx) {
      return Resp.fail(bx.getCode(), bx.getMessage());
    }
    return Resp.fail(Code.ERROR, ex.getMessage());
  }
}
