package com.qingka.minimal.xtgl.sppz.yjdj;

import com.qingka.minimal.common.Code;
import com.qingka.minimal.common.Resp;
import com.qingka.minimal.config.AuthGate;
import com.qingka.minimal.security.LoginSes;
import com.qingka.minimal.xtgl.sppz.yjdj.exception.YjdjBizEx;
import com.qingka.minimal.xtgl.sppz.yjdj.service.YjdjSvc;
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

@RestController("xtglSppzYjdjCtl")
@RequestMapping({ "/api/xtgl/sppz/yjdj", "/api/system/yjdj", "/api/system/legacy-yjdj" })
public class YjdjCtl {
  private final YjdjSvc yjdjSvc;

  public YjdjCtl(YjdjSvc yjdjSvc) {
    this.yjdjSvc = yjdjSvc;
  }

  @GetMapping({ "/huoyuan", "/huoyuan-list" })
  public Resp<List<Map<String, Object>>> getHuoyuan(HttpServletRequest request) {
    try {
      return Resp.success(yjdjSvc.getHuoyuanList(uid(request)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping({ "/fenlei", "/fenlei-list" })
  public Resp<List<Map<String, Object>>> getFenlei(HttpServletRequest request) {
    try {
      return Resp.success(yjdjSvc.getFenleiList(uid(request)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping({ "/fenlei-create", "/fenleiCreate" })
  public Resp<Map<String, Object>> createFenlei(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(yjdjSvc.createFenlei(uid(request), toText(payload == null ? null : payload.get("name"))));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping({ "/goods", "/api-class-get", "/apiClassGet" })
  public Resp<Map<String, Object>> getGoods(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(
        yjdjSvc.getGoods(
          uid(request),
          toInt(payload == null ? null : payload.get("hid")),
          toInt(payload == null ? null : payload.get("interfaceType"))
        )
      );
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping({ "/refresh-remote", "/refreshRemote" })
  public Resp<Map<String, Object>> refreshRemote(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(
        yjdjSvc.refreshRemote(
          uid(request),
          toInt(payload == null ? null : payload.get("hid")),
          toInt(payload == null ? null : payload.get("interfaceType"))
        )
      );
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping({ "/add-class", "/addClass" })
  public Resp<Map<String, Object>> addClass(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(
        yjdjSvc.addClass(
          uid(request),
          toInt(payload == null ? null : payload.get("hid")),
          toInt(payload == null ? null : payload.get("cateId")),
          toText(payload == null ? null : payload.get("addMode")),
          toDouble(payload == null ? null : payload.get("addCode")),
          toDouble(payload == null ? null : payload.get("addPlus")),
          toInt(payload == null ? null : payload.get("interfaceType")),
          toStringList(payload == null ? null : payload.get("list"))
        )
      );
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping({ "/preview-add-class", "/previewAddClass" })
  public Resp<Map<String, Object>> previewAddClass(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(
        yjdjSvc.previewAddClass(
          uid(request),
          toInt(payload == null ? null : payload.get("hid")),
          toInt(payload == null ? null : payload.get("cateId")),
          toText(payload == null ? null : payload.get("addMode")),
          toDouble(payload == null ? null : payload.get("addCode")),
          toDouble(payload == null ? null : payload.get("addPlus")),
          toInt(payload == null ? null : payload.get("interfaceType")),
          toStringList(payload == null ? null : payload.get("list"))
        )
      );
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping({ "/task-create", "/taskCreate" })
  public Resp<Map<String, Object>> createTask(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(
        yjdjSvc.createTask(
          uid(request),
          toText(payload == null ? null : payload.get("action")),
          toMap(payload == null ? null : payload.get("payload"))
        )
      );
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping({ "/task-list", "/tasks" })
  public Resp<List<Map<String, Object>>> listTasks(
    @RequestParam(value = "limit", required = false) Integer limit,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(yjdjSvc.listTasks(uid(request), limit));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping({ "/task", "/task-detail" })
  public Resp<Map<String, Object>> getTask(
    @RequestParam(value = "taskId", required = false) String taskId,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(yjdjSvc.getTask(uid(request), taskId));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping({ "/task-retry", "/taskRetry" })
  public Resp<Map<String, Object>> retryTask(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(yjdjSvc.retryTask(uid(request), toText(payload == null ? null : payload.get("taskId"))));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping({ "/update-price", "/updatePrice" })
  public Resp<Map<String, Object>> updatePrice(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(
        yjdjSvc.updatePrice(
          uid(request),
          toInt(payload == null ? null : payload.get("hid")),
          toText(payload == null ? null : payload.get("addMode")),
          toDouble(payload == null ? null : payload.get("addCode")),
          toDouble(payload == null ? null : payload.get("addPlus")),
          toInt(payload == null ? null : payload.get("interfaceType"))
        )
      );
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping({ "/update-content", "/updateContent" })
  public Resp<Map<String, Object>> updateContent(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(
        yjdjSvc.updateContent(
          uid(request),
          toInt(payload == null ? null : payload.get("hid")),
          toInt(payload == null ? null : payload.get("interfaceType"))
        )
      );
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping({ "/update-name", "/updateName" })
  public Resp<Map<String, Object>> updateName(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(
        yjdjSvc.updateName(
          uid(request),
          toInt(payload == null ? null : payload.get("hid")),
          toInt(payload == null ? null : payload.get("interfaceType"))
        )
      );
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping({ "/check-balance", "/checkBalance" })
  public Resp<Map<String, Object>> checkBalance(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(yjdjSvc.checkBalance(uid(request), toInt(payload == null ? null : payload.get("hid"))));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping({ "/replace-keyword", "/ghgjc" })
  public Resp<Map<String, Object>> replaceKeyword(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(
        yjdjSvc.replaceKeyword(
          uid(request),
          toInt(payload == null ? null : payload.get("hid")),
          toText(payload == null ? null : payload.get("oldKeyword")),
          toText(payload == null ? null : payload.get("newKeyword"))
        )
      );
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  private Integer uid(HttpServletRequest request) {
    LoginSes ses = (LoginSes) request.getAttribute(AuthGate.LOGIN_SESSION_ATTR);
    if (ses == null || ses.getUserId() == null || ses.getUserId() <= 0) {
      throw new YjdjBizEx(401, "Unauthorized");
    }
    return ses.getUserId();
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

  private Double toDouble(Object value) {
    if (value == null) {
      return null;
    }
    if (value instanceof Number number) {
      return number.doubleValue();
    }
    try {
      String text = String.valueOf(value).trim();
      if (text.isEmpty()) {
        return null;
      }
      return Double.parseDouble(text);
    } catch (Exception ignored) {
      return null;
    }
  }

  private String toText(Object value) {
    return value == null ? null : String.valueOf(value);
  }

  private Map<String, Object> toMap(Object raw) {
    if (raw == null) {
      return Map.of();
    }
    if (raw instanceof Map<?, ?> source) {
      Map<String, Object> out = new LinkedHashMap<>();
      for (Map.Entry<?, ?> entry : source.entrySet()) {
        if (entry.getKey() != null) {
          out.put(String.valueOf(entry.getKey()), entry.getValue());
        }
      }
      return out;
    }
    return Map.of();
  }

  private List<String> toStringList(Object raw) {
    if (raw == null) {
      return new ArrayList<>();
    }

    Set<String> unique = new LinkedHashSet<>();

    if (raw instanceof List<?> list) {
      for (Object item : list) {
        String value = item == null ? "" : String.valueOf(item).trim();
        if (!value.isEmpty()) {
          unique.add(value);
        }
      }
      return new ArrayList<>(unique);
    }

    String text = String.valueOf(raw).trim();
    if (text.isEmpty()) {
      return new ArrayList<>();
    }
    String[] parts = text.split("[,，\\s]+");
    for (String part : parts) {
      String value = part == null ? "" : part.trim();
      if (!value.isEmpty()) {
        unique.add(value);
      }
    }
    return new ArrayList<>(unique);
  }

  private <T> Resp<T> fail(RuntimeException ex) {
    if (ex instanceof YjdjBizEx bizEx) {
      return Resp.fail(bizEx.getCode(), bizEx.getMessage());
    }
    return Resp.fail(Code.ERROR, ex.getMessage());
  }
}
