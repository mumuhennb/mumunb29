package com.qingka.minimal.xtgl.sppz.hyjk;

import com.qingka.minimal.common.Code;
import com.qingka.minimal.common.Resp;
import com.qingka.minimal.config.AuthGate;
import com.qingka.minimal.security.LoginSes;
import com.qingka.minimal.xtgl.sppz.hyjk.exception.HyjkBizEx;
import com.qingka.minimal.xtgl.sppz.hyjk.service.HyjkSvc;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController("xtglSppzHyjkCtl")
@RequestMapping({ "/api/xtgl/sppz/hyjk", "/api/system/jkhy" })
public class HyjkCtl {
  private final HyjkSvc hyjkSvc;

  public HyjkCtl(HyjkSvc hyjkSvc) {
    this.hyjkSvc = hyjkSvc;
  }

  @GetMapping("/all-fenlei")
  public Resp<List<Map<String, Object>>> getAllFenlei(HttpServletRequest request) {
    try {
      return Resp.success(hyjkSvc.getAllFenlei(uid(request)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/huoyuan-with-fenlei")
  public Resp<Map<String, Object>> getHuoyuanWithFenlei(HttpServletRequest request) {
    try {
      return Resp.success(hyjkSvc.getHuoyuanWithFenlei(uid(request)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/config")
  public Resp<Map<String, Object>> getConfig(HttpServletRequest request) {
    try {
      return Resp.success(hyjkSvc.getConfig(uid(request)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/config")
  public Resp<Boolean> saveConfig(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      hyjkSvc.saveConfig(uid(request), payload);
      return Resp.success(true);
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/config/base")
  public Resp<Boolean> saveBaseConfig(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      hyjkSvc.saveBaseConfig(uid(request), payload);
      return Resp.success(true);
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/config/sources")
  public Resp<Boolean> saveSourcesConfig(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      hyjkSvc.saveSourcesConfig(uid(request), payload);
      return Resp.success(true);
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/config/rules")
  public Resp<Boolean> saveRulesConfig(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      hyjkSvc.saveRulesConfig(uid(request), payload);
      return Resp.success(true);
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @DeleteMapping("/config")
  public Resp<Boolean> clearConfig(HttpServletRequest request) {
    try {
      hyjkSvc.clearAllConfig(uid(request));
      return Resp.success(true);
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/logs")
  public Resp<Map<String, Object>> getLogs(
    @RequestParam(defaultValue = "1") int page,
    @RequestParam(name = "page_size", defaultValue = "50") int pageSize,
    @RequestParam(required = false) String field,
    @RequestParam(required = false) String kw,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(hyjkSvc.getLogs(uid(request), page, pageSize, field, kw));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/showdoc/test")
  public Resp<Map<String, Object>> testShowdoc(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(hyjkSvc.testShowdocPush(uid(request), payload == null ? null : toText(payload.get("url"))));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/showdoc/qrcode")
  public Resp<Map<String, Object>> getShowdocQrcode(HttpServletRequest request) {
    try {
      return Resp.success(hyjkSvc.getShowdocQrcode(uid(request)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/showdoc/scan-status")
  public Resp<Map<String, Object>> getShowdocScanStatus(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(
        hyjkSvc.getShowdocScanStatus(uid(request), payload == null ? null : toText(payload.get("qrscene")))
      );
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/prefix/execute")
  public Resp<Map<String, Object>> executePrefixReplace(HttpServletRequest request) {
    try {
      return Resp.success(hyjkSvc.executePrefixReplace(uid(request)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/prefix/impact-preview")
  public Resp<Map<String, Object>> previewPrefixReplaceImpact(HttpServletRequest request) {
    try {
      return Resp.success(hyjkSvc.previewPrefixReplaceImpact(uid(request)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/prefix/preview")
  public Resp<Map<String, Object>> previewAddPrefix(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(
        hyjkSvc.applyAddPrefixPreview(
          uid(request),
          payload == null ? null : toText(payload.get("name")),
          payload == null ? null : toText(payload.get("fenlei_id"))
        )
      );
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  private Integer uid(HttpServletRequest request) {
    LoginSes ses = (LoginSes) request.getAttribute(AuthGate.LOGIN_SESSION_ATTR);
    return ses == null ? null : ses.getUserId();
  }

  private String toText(Object value) {
    return value == null ? null : String.valueOf(value);
  }

  private <T> Resp<T> fail(RuntimeException ex) {
    if (ex instanceof HyjkBizEx bizEx) {
      return Resp.fail(bizEx.getCode(), bizEx.getMessage());
    }
    return Resp.fail(Code.ERROR, ex.getMessage());
  }
}
