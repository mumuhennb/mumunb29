package com.qingka.minimal.xtgl.sppz.spsz;

import com.qingka.minimal.common.Code;
import com.qingka.minimal.common.Resp;
import com.qingka.minimal.config.AuthGate;
import com.qingka.minimal.security.LoginSes;
import com.qingka.minimal.xtgl.sppz.spsz.exception.SpszBizEx;
import com.qingka.minimal.xtgl.sppz.spsz.service.SpszSvc;
import jakarta.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController("xtglSppzSpszCtl")
@RequestMapping({ "/api/xtgl/sppz/spsz", "/api/system/shangpin" })
public class SpszCtl {
  private final SpszSvc spszSvc;

  public SpszCtl(SpszSvc spszSvc) {
    this.spszSvc = spszSvc;
  }

  @GetMapping({ "/fenlei-options", "/options/fenlei" })
  public Resp<List<Map<String, Object>>> getFenleiOptions(HttpServletRequest request) {
    try {
      return Resp.success(spszSvc.getFenleiOptions(uid(request)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping({ "/huoyuan-options", "/options/huoyuan" })
  public Resp<List<Map<String, Object>>> getHuoyuanOptions(HttpServletRequest request) {
    try {
      return Resp.success(spszSvc.getHuoyuanOptions(uid(request)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping({ "/classlist", "/list" })
  public Resp<Map<String, Object>> classList(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(spszSvc.classList(uid(request), toMap(payload)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping({ "/upclass", "/save" })
  public Resp<Boolean> upclass(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      spszSvc.upclass(uid(request), toMap(payload));
      return Resp.success(true);
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping({ "/deleteclass", "/remove" })
  public Resp<Boolean> deleteClass(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      spszSvc.deleteClass(uid(request), toInt(payload == null ? null : payload.get("cid")));
      return Resp.success(true);
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping({ "/batchdeleteclass", "/batch-delete" })
  public Resp<Boolean> batchDeleteClass(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      spszSvc.batchDeleteClass(uid(request), toIntList(payload == null ? null : payload.get("cids")));
      return Resp.success(true);
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/batchupdatestatus")
  public Resp<Boolean> batchUpdateStatus(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      spszSvc.batchUpdateStatus(
        uid(request),
        toIntList(payload == null ? null : payload.get("cids")),
        toInt(payload == null ? null : payload.get("status"))
      );
      return Resp.success(true);
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/batchupdatepricesort")
  public Resp<Boolean> batchUpdatePriceSort(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      spszSvc.batchUpdatePriceSort(uid(request), toMapList(payload == null ? null : payload.get("updates")));
      return Resp.success(true);
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping({ "/upclass-pl", "/upclass_pl" })
  public Resp<Map<String, Object>> upclassPl(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(spszSvc.upclassPl(uid(request), toMap(payload)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/batchaddsecretprice2")
  public Resp<Map<String, Object>> batchAddSecretPrice(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(spszSvc.batchAddSecretPrice(uid(request), toMap(payload)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping({ "/keyword-update", "/keyword_update" })
  public Resp<Map<String, Object>> keywordUpdate(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(spszSvc.keywordUpdate(uid(request), toMap(payload)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping({ "/smart-sort", "/smart_sort" })
  public Resp<Map<String, Object>> smartSort(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(spszSvc.smartSort(uid(request), toMap(payload)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping({ "/dispatch", "/classapi" })
  public Resp<Object> dispatch(
    @RequestParam(value = "act", required = false) String act,
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      String action = act == null ? "" : act.trim();
      Map<String, Object> body = toMap(payload);
      Integer currentUid = uid(request);
      return switch (action) {
        case "classlist", "list" -> Resp.success(spszSvc.classList(currentUid, body));
        case "upclass", "save" -> {
          spszSvc.upclass(currentUid, body);
          yield Resp.success(true);
        }
        case "deleteclass", "remove" -> {
          spszSvc.deleteClass(currentUid, toInt(body.get("cid")));
          yield Resp.success(true);
        }
        case "batchdeleteclass", "batch-delete" -> {
          spszSvc.batchDeleteClass(currentUid, toIntList(body.get("cids")));
          yield Resp.success(true);
        }
        case "batchupdatestatus" -> {
          spszSvc.batchUpdateStatus(currentUid, toIntList(body.get("cids")), toInt(body.get("status")));
          yield Resp.success(true);
        }
        case "batchupdatepricesort" -> {
          spszSvc.batchUpdatePriceSort(currentUid, toMapList(body.get("updates")));
          yield Resp.success(true);
        }
        case "upclass_pl", "upclass-pl" -> Resp.success(spszSvc.upclassPl(currentUid, body));
        case "batchaddsecretprice2" -> Resp.success(spszSvc.batchAddSecretPrice(currentUid, body));
        case "keyword_update", "keyword-update" -> Resp.success(spszSvc.keywordUpdate(currentUid, body));
        case "smart_sort", "smart-sort" -> Resp.success(spszSvc.smartSort(currentUid, body));
        default -> throw new SpszBizEx(400, "unknown act");
      };
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  private Integer uid(HttpServletRequest request) {
    LoginSes ses = (LoginSes) request.getAttribute(AuthGate.LOGIN_SESSION_ATTR);
    if (ses == null || ses.getUserId() == null || ses.getUserId() <= 0) {
      throw new SpszBizEx(401, "Unauthorized");
    }
    return ses.getUserId();
  }

  private Map<String, Object> toMap(Map<String, Object> source) {
    if (source == null) {
      return new LinkedHashMap<>();
    }
    return new LinkedHashMap<>(source);
  }

  private Integer toInt(Object value) {
    if (value == null) {
      return null;
    }
    if (value instanceof Number number) {
      return number.intValue();
    }
    try {
      String text = String.valueOf(value).trim();
      if (text.isEmpty()) {
        return null;
      }
      return (int) Math.round(Double.parseDouble(text));
    } catch (Exception ignored) {
      return null;
    }
  }

  private List<Integer> toIntList(Object raw) {
    if (raw == null) {
      return new ArrayList<>();
    }
    Set<Integer> set = new LinkedHashSet<>();

    if (raw instanceof List<?> list) {
      for (Object item : list) {
        Integer value = toInt(item);
        if (value != null && value > 0) {
          set.add(value);
        }
      }
      return new ArrayList<>(set);
    }

    String text = String.valueOf(raw).trim();
    if (text.isEmpty()) {
      return new ArrayList<>();
    }
    String[] parts = text.split("[,，;；\\s]+");
    for (String part : parts) {
      Integer value = toInt(part);
      if (value != null && value > 0) {
        set.add(value);
      }
    }
    return new ArrayList<>(set);
  }

  private List<Map<String, Object>> toMapList(Object raw) {
    List<Map<String, Object>> out = new ArrayList<>();
    if (!(raw instanceof List<?> list)) {
      return out;
    }
    for (Object item : list) {
      if (item instanceof Map<?, ?> source) {
        Map<String, Object> row = new LinkedHashMap<>();
        for (Map.Entry<?, ?> entry : source.entrySet()) {
          if (entry.getKey() != null) {
            row.put(String.valueOf(entry.getKey()), entry.getValue());
          }
        }
        out.add(row);
      }
    }
    return out;
  }

  private <T> Resp<T> fail(RuntimeException ex) {
    if (ex instanceof SpszBizEx bizEx) {
      return Resp.fail(bizEx.getCode(), bizEx.getMessage());
    }
    return Resp.fail(Code.ERROR, ex.getMessage());
  }
}
