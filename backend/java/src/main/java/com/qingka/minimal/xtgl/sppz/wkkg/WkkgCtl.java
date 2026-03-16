package com.qingka.minimal.xtgl.sppz.wkkg;

import com.qingka.minimal.common.Code;
import com.qingka.minimal.common.Resp;
import com.qingka.minimal.config.AuthGate;
import com.qingka.minimal.security.LoginSes;
import com.qingka.minimal.xtgl.sppz.wkkg.exception.WkkgBizEx;
import com.qingka.minimal.xtgl.sppz.wkkg.service.WkkgSvc;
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

@RestController("xtglSppzWkkgCtl")
@RequestMapping({ "/api/xtgl/sppz/wkkg", "/api/system/classkaiguan", "/api/system/legacy-classkaiguan" })
public class WkkgCtl {
  private final WkkgSvc wkkgSvc;

  public WkkgCtl(WkkgSvc wkkgSvc) {
    this.wkkgSvc = wkkgSvc;
  }

  @GetMapping({ "", "/", "/list" })
  public Resp<Map<String, Object>> list(
    @RequestParam(value = "page", defaultValue = "1") int page,
    @RequestParam(value = "size", defaultValue = "20") int size,
    @RequestParam(value = "keyword", required = false) String keyword,
    @RequestParam(value = "fenlei", required = false) Integer fenlei,
    @RequestParam(value = "docking", required = false) Integer docking,
    @RequestParam(value = "status", required = false) Integer status,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(wkkgSvc.list(uid(request), page, size, keyword, fenlei, docking, status));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping({ "/fenlei-options", "/options/fenlei" })
  public Resp<List<Map<String, Object>>> fenleiOptions(HttpServletRequest request) {
    try {
      return Resp.success(wkkgSvc.fenleiOptions(uid(request)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping({ "/huoyuan-options", "/options/huoyuan" })
  public Resp<List<Map<String, Object>>> huoyuanOptions(HttpServletRequest request) {
    try {
      return Resp.success(wkkgSvc.huoyuanOptions(uid(request)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping({ "/update" })
  public Resp<Boolean> updateOne(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      Map<String, Object> body = toMap(payload);
      Integer cid = toInt(body.get("cid"));
      Map<String, Object> updates = toUpdates(body.get("updates"));
      if (updates.isEmpty()) {
        updates = new LinkedHashMap<>(body);
        updates.remove("cid");
        updates.remove("updates");
      }
      wkkgSvc.updateOne(uid(request), cid, updates);
      return Resp.success(true);
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping({ "/batch-update" })
  public Resp<Boolean> batchUpdate(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      Map<String, Object> body = toMap(payload);
      List<Integer> cids = toIntList(body.get("cids"));
      Map<String, Object> updates = toUpdates(body.get("updates"));
      if (updates.isEmpty()) {
        updates = new LinkedHashMap<>(body);
        updates.remove("cids");
        updates.remove("updates");
      }
      wkkgSvc.batchUpdate(uid(request), cids, updates);
      return Resp.success(true);
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping({ "/dispatch", "/classkaiguanapi" })
  public Resp<Object> dispatch(
    @RequestParam(value = "act", required = false) String act,
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      Integer currentUid = uid(request);
      String action = toText(act);
      Map<String, Object> body = toMap(payload);
      return switch (action) {
        case "list", "classkaiguan_list" -> Resp.success(
          wkkgSvc.list(
            currentUid,
            toInt(body.get("page"), 1),
            toInt(body.get("size"), 20),
            toText(body.get("keyword")),
            toInt(body.get("fenlei")),
            toInt(body.get("docking")),
            toInt(body.get("status"))
          )
        );
        case "fenlei_options" -> Resp.success(wkkgSvc.fenleiOptions(currentUid));
        case "huoyuan_options" -> Resp.success(wkkgSvc.huoyuanOptions(currentUid));
        case "update" -> {
          Integer cid = toInt(body.get("cid"));
          Map<String, Object> updates = toUpdates(body.get("updates"));
          if (updates.isEmpty()) {
            updates = new LinkedHashMap<>(body);
            updates.remove("cid");
            updates.remove("updates");
          }
          wkkgSvc.updateOne(currentUid, cid, updates);
          yield Resp.success(true);
        }
        case "batch_update", "batchUpdate" -> {
          List<Integer> cids = toIntList(body.get("cids"));
          Map<String, Object> updates = toUpdates(body.get("updates"));
          if (updates.isEmpty()) {
            updates = new LinkedHashMap<>(body);
            updates.remove("cids");
            updates.remove("updates");
          }
          wkkgSvc.batchUpdate(currentUid, cids, updates);
          yield Resp.success(true);
        }
        default -> throw new WkkgBizEx(400, "unknown act");
      };
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  private Integer uid(HttpServletRequest request) {
    LoginSes ses = (LoginSes) request.getAttribute(AuthGate.LOGIN_SESSION_ATTR);
    if (ses == null || ses.getUserId() == null || ses.getUserId() <= 0) {
      throw new WkkgBizEx(401, "Unauthorized");
    }
    return ses.getUserId();
  }

  private Map<String, Object> toMap(Map<String, Object> source) {
    if (source == null) {
      return new LinkedHashMap<>();
    }
    return new LinkedHashMap<>(source);
  }

  private Map<String, Object> toUpdates(Object raw) {
    if (!(raw instanceof Map<?, ?> source)) {
      return new LinkedHashMap<>();
    }
    Map<String, Object> out = new LinkedHashMap<>();
    for (Map.Entry<?, ?> entry : source.entrySet()) {
      if (entry.getKey() != null) {
        out.put(String.valueOf(entry.getKey()), entry.getValue());
      }
    }
    return out;
  }

  private String toText(Object value) {
    if (value == null) {
      return "";
    }
    return String.valueOf(value).trim();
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

  private int toInt(Object value, int fallback) {
    Integer out = toInt(value);
    return out == null ? fallback : out;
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
    String[] parts = text.split("[,\\uFF0C\\s]+");
    for (String part : parts) {
      Integer value = toInt(part);
      if (value != null && value > 0) {
        set.add(value);
      }
    }
    return new ArrayList<>(set);
  }

  private <T> Resp<T> fail(RuntimeException ex) {
    if (ex instanceof WkkgBizEx bizEx) {
      return Resp.fail(bizEx.getCode(), bizEx.getMessage());
    }
    return Resp.fail(Code.ERROR, ex.getMessage());
  }
}

