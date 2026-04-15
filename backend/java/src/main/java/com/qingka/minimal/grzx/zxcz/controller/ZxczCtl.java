package com.qingka.minimal.grzx.zxcz.controller;

import com.qingka.common.exception.BizException;
import com.qingka.minimal.common.Code;
import com.qingka.minimal.common.Resp;
import com.qingka.minimal.config.AuthGate;
import com.qingka.minimal.grzx.zxcz.dto.ZxczCreateReq;
import com.qingka.minimal.grzx.zxcz.dto.ZxczKamiReq;
import com.qingka.minimal.grzx.zxcz.dto.ZxczRepairReq;
import com.qingka.minimal.grzx.zxcz.dto.ZxczSubmitReq;
import com.qingka.minimal.grzx.zxcz.service.ZxczSvc;
import com.qingka.minimal.security.LoginSes;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Collections;
import java.util.Map;
import java.util.function.Supplier;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/grzx/zxcz")
public class ZxczCtl {
  private final ZxczSvc zxczSvc;

  public ZxczCtl(ZxczSvc zxczSvc) {
    this.zxczSvc = zxczSvc;
  }

  @GetMapping("/overview")
  public Resp<Map<String, Object>> overview(HttpServletRequest request) {
    return run(() -> zxczSvc.overview(uid(request)));
  }

  @GetMapping("/orders")
  public Resp<Map<String, Object>> orders(
    @RequestParam(name = "page", defaultValue = "1") Integer page,
    @RequestParam(name = "size", defaultValue = "20") Integer size,
    @RequestParam(name = "status", required = false) Integer status,
    @RequestParam(name = "keyword", required = false) String keyword,
    @RequestParam(name = "uidKeyword", required = false) String uidKeyword,
    @RequestParam(name = "startAt", required = false) String startAt,
    @RequestParam(name = "endAt", required = false) String endAt,
    HttpServletRequest request
  ) {
    return run(() -> zxczSvc.listOrders(uid(request), page, size, status, keyword, uidKeyword, startAt, endAt));
  }

  @GetMapping("/orders/export")
  public Resp<Map<String, Object>> exportOrders(
    @RequestParam(name = "status", required = false) Integer status,
    @RequestParam(name = "keyword", required = false) String keyword,
    @RequestParam(name = "uidKeyword", required = false) String uidKeyword,
    @RequestParam(name = "startAt", required = false) String startAt,
    @RequestParam(name = "endAt", required = false) String endAt,
    HttpServletRequest request
  ) {
    return run(() -> zxczSvc.exportOrders(uid(request), status, keyword, uidKeyword, startAt, endAt));
  }

  @PostMapping("/create")
  public Resp<Map<String, Object>> create(@RequestBody ZxczCreateReq req, HttpServletRequest request) {
    return run(() -> zxczSvc.createOrder(uid(request), req == null ? null : req.getMoney(), ip(request), host(request)));
  }

  @PostMapping("/submit")
  public Resp<Map<String, Object>> submit(@RequestBody ZxczSubmitReq req, HttpServletRequest request) {
    return run(() ->
      zxczSvc.submitPay(
        uid(request),
        req == null ? null : req.getOutTradeNo(),
        req == null ? null : req.getType(),
        baseUrl(request),
        host(request)
      )
    );
  }

  @PostMapping("/qrcode")
  public Resp<Map<String, Object>> qrcode(@RequestBody ZxczSubmitReq req, HttpServletRequest request) {
    return run(() ->
      zxczSvc.qrcode(
        uid(request),
        req == null ? null : req.getOutTradeNo(),
        req == null ? null : req.getType(),
        baseUrl(request),
        host(request)
      )
    );
  }

  @GetMapping("/status")
  public Resp<Map<String, Object>> status(@RequestParam("outTradeNo") String outTradeNo, HttpServletRequest request) {
    return run(() -> zxczSvc.queryStatus(uid(request), outTradeNo));
  }

  @PostMapping("/repair")
  public Resp<Map<String, Object>> repair(@RequestBody ZxczRepairReq req, HttpServletRequest request) {
    return run(() -> zxczSvc.repairOrder(uid(request), req == null ? null : req.getOutTradeNo(), req == null ? null : req.getReason()));
  }

  @PostMapping("/kami/verify")
  public Resp<Map<String, Object>> verifyKami(@RequestBody ZxczKamiReq req, HttpServletRequest request) {
    return run(() -> zxczSvc.verifyKami(uid(request), req == null ? null : req.getKamiCode()));
  }

  @PostMapping("/kami/redeem")
  public Resp<Map<String, Object>> redeemKami(@RequestBody ZxczKamiReq req, HttpServletRequest request) {
    return run(() ->
      zxczSvc.redeemKami(
        uid(request),
        req == null ? null : req.getKamiCode(),
        ip(request),
        host(request)
      )
    );
  }

  @RequestMapping(value = "/notify_url.php", method = { RequestMethod.GET, RequestMethod.POST }, produces = MediaType.TEXT_PLAIN_VALUE)
  public String notify(@RequestParam Map<String, String> queryParams) {
    return zxczSvc.notifyCallback(queryParams == null ? Collections.emptyMap() : queryParams);
  }

  @GetMapping(value = "/return_url.php", produces = MediaType.TEXT_HTML_VALUE)
  public String payReturn(@RequestParam Map<String, String> queryParams, HttpServletRequest request) {
    return zxczSvc.returnPage(queryParams == null ? Collections.emptyMap() : queryParams, frontPayPageUrl(request));
  }

  private Integer uid(HttpServletRequest request) {
    LoginSes ses = (LoginSes) request.getAttribute(AuthGate.LOGIN_SESSION_ATTR);
    return ses == null ? null : ses.getUserId();
  }

  private String baseUrl(HttpServletRequest request) {
    String proto = header(request, "X-Forwarded-Proto", request.getScheme());
    return proto + "://" + host(request);
  }

  private String host(HttpServletRequest request) {
    String forwardedHost = header(request, "X-Forwarded-Host", null);
    if (forwardedHost != null && !forwardedHost.isBlank()) {
      return forwardedHost.split(",")[0].trim();
    }
    String host = header(request, "Host", null);
    if (host != null && !host.isBlank()) {
      return host;
    }
    int port = request.getServerPort();
    if (port == 80 || port == 443) {
      return request.getServerName();
    }
    return request.getServerName() + ":" + port;
  }

  private String ip(HttpServletRequest request) {
    String xff = header(request, "X-Forwarded-For", null);
    if (xff != null && !xff.isBlank()) {
      return xff.split(",")[0].trim();
    }
    String realIp = header(request, "X-Real-IP", null);
    if (realIp != null && !realIp.isBlank()) {
      return realIp;
    }
    return request.getRemoteAddr();
  }

  private String frontPayPageUrl(HttpServletRequest request) {
    return baseUrl(request) + "/#/grzx/zxcz";
  }

  private String header(HttpServletRequest request, String name, String fallback) {
    String value = request.getHeader(name);
    if (value == null || value.isBlank()) {
      return fallback;
    }
    return value.trim();
  }

  private <T> Resp<T> run(Supplier<T> action) {
    try {
      return Resp.success(action.get());
    } catch (BizException ex) {
      return Resp.fail(ex.getCode(), ex.getMessage());
    } catch (RuntimeException ex) {
      String message = ex.getMessage() == null || ex.getMessage().isBlank() ? "操作失败" : ex.getMessage();
      return Resp.fail(Code.ERROR, message);
    }
  }
}
