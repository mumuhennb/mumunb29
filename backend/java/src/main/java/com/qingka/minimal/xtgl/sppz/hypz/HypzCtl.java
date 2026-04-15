package com.qingka.minimal.xtgl.sppz.hypz;

import com.qingka.minimal.common.Code;
import com.qingka.minimal.common.PageData;
import com.qingka.minimal.common.Resp;
import com.qingka.minimal.config.AuthGate;
import com.qingka.minimal.security.LoginSes;
import com.qingka.minimal.xtgl.sppz.hypz.dto.HypzDeleteReq;
import com.qingka.minimal.xtgl.sppz.hypz.dto.HypzSyncReq;
import com.qingka.minimal.xtgl.sppz.hypz.exception.HypzBizEx;
import com.qingka.minimal.xtgl.sppz.hypz.service.HypzSvc;
import com.qingka.minimal.xtgl.sppz.hypz.vo.HypzMetaVo;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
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

@RestController("xtglSppzHypzCtl")
@RequestMapping({ "/api/xtgl/sppz/hypz", "/api/system/huoyuan", "/api/system/legacy-huoyuan" })
public class HypzCtl {
  private final HypzSvc hypzSvc;

  public HypzCtl(HypzSvc hypzSvc) {
    this.hypzSvc = hypzSvc;
  }

  @GetMapping("/meta")
  public Resp<HypzMetaVo> meta(HttpServletRequest request) {
    try {
      return Resp.success(hypzSvc.meta(uid(request)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping({ "", "/", "/list" })
  public Resp<PageData<Map<String, Object>>> list(
    @RequestParam(defaultValue = "1") int page,
    @RequestParam(defaultValue = "25") int size,
    @RequestParam(required = false) String keyword,
    @RequestParam(required = false) String pt,
    @RequestParam(name = "biz_category", required = false) String bizCategory,
    @RequestParam(required = false) String status,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(hypzSvc.list(uid(request), page, size, keyword, pt, bizCategory, status));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping({ "", "/" })
  public Resp<Integer> create(@RequestBody(required = false) Map<String, Object> payload, HttpServletRequest request) {
    try {
      return Resp.success(hypzSvc.create(uid(request), payload));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PutMapping("/{hid}")
  public Resp<Boolean> update(
    @PathVariable Integer hid,
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(hypzSvc.update(uid(request), hid, payload));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/sync-balance")
  public Resp<Map<String, Object>> syncBalance(@RequestBody(required = false) HypzSyncReq req, HttpServletRequest request) {
    try {
      return Resp.success(hypzSvc.syncBalance(uid(request), req == null ? null : req.getIds()));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @DeleteMapping({ "", "/" })
  public Resp<Boolean> deleteBatch(@RequestBody(required = false) HypzDeleteReq req, HttpServletRequest request) {
    try {
      return Resp.success(hypzSvc.deleteBatch(uid(request), req == null ? null : req.getIds()));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @DeleteMapping("/{hid}")
  public Resp<Boolean> deleteOne(@PathVariable Integer hid, HttpServletRequest request) {
    try {
      return Resp.success(hypzSvc.deleteOne(uid(request), hid));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/yylw/services")
  public Resp<List<Map<String, Object>>> listYylwServices(HttpServletRequest request) {
    try {
      return Resp.success(hypzSvc.listYylwServiceConfigs(uid(request)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/yylw/services")
  public Resp<Boolean> saveYylwService(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(hypzSvc.saveYylwServiceConfig(uid(request), payload));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @DeleteMapping("/yylw/services/{serviceKey}")
  public Resp<Boolean> deleteYylwService(@PathVariable String serviceKey, HttpServletRequest request) {
    try {
      return Resp.success(hypzSvc.deleteYylwServiceConfig(uid(request), serviceKey));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/yylw/services/init")
  public Resp<Map<String, Object>> initYylwServices(HttpServletRequest request) {
    try {
      return Resp.success(hypzSvc.initYylwServiceConfigs(uid(request)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/zwlw/services")
  public Resp<List<Map<String, Object>>> listZwlwServices(HttpServletRequest request) {
    try {
      return Resp.success(hypzSvc.listZwlwServiceConfigs(uid(request)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/zwlw/services")
  public Resp<Boolean> saveZwlwService(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(hypzSvc.saveZwlwServiceConfig(uid(request), payload));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @DeleteMapping("/zwlw/services/{serviceKey}")
  public Resp<Boolean> deleteZwlwService(@PathVariable String serviceKey, HttpServletRequest request) {
    try {
      return Resp.success(hypzSvc.deleteZwlwServiceConfig(uid(request), serviceKey));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/zwlw/services/init")
  public Resp<Map<String, Object>> initZwlwServices(HttpServletRequest request) {
    try {
      return Resp.success(hypzSvc.initZwlwServiceConfigs(uid(request)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/adzs/services")
  public Resp<List<Map<String, Object>>> listAdzsServices(HttpServletRequest request) {
    try {
      return Resp.success(hypzSvc.listAdzsServiceConfigs(uid(request)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/adzs/services")
  public Resp<Boolean> saveAdzsService(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(hypzSvc.saveAdzsServiceConfig(uid(request), payload));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @DeleteMapping("/adzs/services/{serviceKey}")
  public Resp<Boolean> deleteAdzsService(@PathVariable String serviceKey, HttpServletRequest request) {
    try {
      return Resp.success(hypzSvc.deleteAdzsServiceConfig(uid(request), serviceKey));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/adzs/services/init")
  public Resp<Map<String, Object>> initAdzsServices(HttpServletRequest request) {
    try {
      return Resp.success(hypzSvc.initAdzsServiceConfigs(uid(request)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/huoyuanlist")
  public Resp<PageData<Map<String, Object>>> legacyList(
    @RequestParam(defaultValue = "1") int page,
    @RequestParam(name = "limit", defaultValue = "50") int limit,
    @RequestParam(required = false) String keyword,
    @RequestParam(required = false) String pt,
    @RequestParam(name = "biz_category", required = false) String bizCategory,
    @RequestParam(required = false) String status,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(hypzSvc.list(uid(request), page, limit, keyword, pt, bizCategory, status));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping({ "/huoyuan_del", "/huoyuan-del" })
  public Resp<Boolean> legacyDeleteBatch(@RequestParam(name = "hid") List<Integer> ids, HttpServletRequest request) {
    try {
      return Resp.success(hypzSvc.deleteBatch(uid(request), ids));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping({ "/hy_del", "/hy-del" })
  public Resp<Boolean> legacyDeleteOne(@RequestParam(name = "hid") Integer hid, HttpServletRequest request) {
    try {
      return Resp.success(hypzSvc.deleteOne(uid(request), hid));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/uphuoyuan")
  public Resp<Boolean> legacyUpsert(@RequestParam Map<String, String> params, HttpServletRequest request) {
    try {
      Map<String, String> source = new LinkedHashMap<>(params);
      String serialized = trim(source.get("data"));
      if (!serialized.isEmpty()) {
        Map<String, String> decoded = parseFormEncoded(serialized);
        if (!decoded.isEmpty()) {
          source = decoded;
        }
      }

      String action = trim(source.get("action"));
      if ("add".equalsIgnoreCase(action)) {
        hypzSvc.create(uid(request), new LinkedHashMap<>(source));
        return Resp.success(true);
      }

      Integer hid = toPositiveInt(source.get("hid"));
      if (hid == null) {
        throw new HypzBizEx(400, "hid is required");
      }

      hypzSvc.update(uid(request), hid, new LinkedHashMap<>(source));
      return Resp.success(true);
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  private Map<String, String> parseFormEncoded(String raw) {
    Map<String, String> data = new LinkedHashMap<>();
    if (raw == null || raw.isBlank()) {
      return data;
    }

    for (String part : raw.split("&")) {
      if (part == null || part.isBlank()) continue;
      int idx = part.indexOf('=');
      String k = idx >= 0 ? part.substring(0, idx) : part;
      String v = idx >= 0 ? part.substring(idx + 1) : "";
      data.put(URLDecoder.decode(k, StandardCharsets.UTF_8), URLDecoder.decode(v, StandardCharsets.UTF_8));
    }
    return data;
  }

  private Integer toPositiveInt(String value) {
    try {
      int out = Integer.parseInt(trim(value));
      return out > 0 ? out : null;
    } catch (Exception ignored) {
      return null;
    }
  }

  private Integer uid(HttpServletRequest request) {
    LoginSes ses = (LoginSes) request.getAttribute(AuthGate.LOGIN_SESSION_ATTR);
    return ses == null ? null : ses.getUserId();
  }

  private String trim(String value) {
    return value == null ? "" : value.trim();
  }

  private <T> Resp<T> fail(RuntimeException ex) {
    if (ex instanceof HypzBizEx bizEx) {
      return Resp.fail(bizEx.getCode(), bizEx.getMessage());
    }
    return Resp.fail(Code.ERROR, ex.getMessage());
  }
}
