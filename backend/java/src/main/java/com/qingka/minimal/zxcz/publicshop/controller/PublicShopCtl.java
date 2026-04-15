package com.qingka.minimal.zxcz.publicshop.controller;

import com.qingka.common.exception.BizException;
import com.qingka.minimal.common.Code;
import com.qingka.minimal.common.Resp;
import com.qingka.minimal.zxcz.publicshop.dto.PublicShopCoursesReq;
import com.qingka.minimal.zxcz.publicshop.dto.PublicShopCreateReq;
import com.qingka.minimal.zxcz.publicshop.dto.PublicShopOrderActionReq;
import com.qingka.minimal.zxcz.publicshop.dto.PublicShopRepayReq;
import com.qingka.minimal.zxcz.publicshop.service.PublicShopSvc;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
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
@RequestMapping("/api/zxcz/public")
public class PublicShopCtl {
  private final PublicShopSvc publicShopSvc;

  public PublicShopCtl(PublicShopSvc publicShopSvc) {
    this.publicShopSvc = publicShopSvc;
  }

  @GetMapping("/info")
  public Resp<Map<String, Object>> info(
    @RequestParam(name = "code", required = false) String code,
    @RequestParam(name = "yqm", required = false) String yqm,
    @RequestParam(name = "uid", required = false) Integer uid,
    @RequestParam(name = "shopToken", required = false) String shopToken
  ) {
    return run(() -> publicShopSvc.info(code, yqm, uid, shopToken));
  }

  @GetMapping("/goods")
  public Resp<Map<String, Object>> goods(
    @RequestParam(name = "code", required = false) String code,
    @RequestParam(name = "yqm", required = false) String yqm,
    @RequestParam(name = "uid", required = false) Integer uid,
    @RequestParam(name = "shopToken", required = false) String shopToken,
    @RequestParam(name = "keyword", required = false) String keyword,
    @RequestParam(name = "page", required = false) Integer page,
    @RequestParam(name = "size", required = false) Integer size
  ) {
    return run(() -> publicShopSvc.goods(code, yqm, uid, shopToken, keyword, page, size));
  }

  @PostMapping("/courses")
  public Resp<Map<String, Object>> courses(@RequestBody(required = false) PublicShopCoursesReq req) {
    return run(() -> publicShopSvc.courses(req));
  }

  @PostMapping("/order/create")
  public Resp<Map<String, Object>> createOrder(
    @RequestBody(required = false) PublicShopCreateReq req,
    HttpServletRequest request
  ) {
    return run(() -> publicShopSvc.createOrder(req, ip(request), host(request), baseUrl(request)));
  }

  @PostMapping("/order/repay")
  public Resp<Map<String, Object>> repay(
    @RequestBody(required = false) PublicShopRepayReq req,
    HttpServletRequest request
  ) {
    return run(() -> publicShopSvc.repay(req, ip(request), host(request), baseUrl(request)));
  }

  @GetMapping("/order/query")
  public Resp<Map<String, Object>> queryOrders(
    @RequestParam(name = "code", required = false) String code,
    @RequestParam(name = "yqm", required = false) String yqm,
    @RequestParam(name = "uid", required = false) Integer uid,
    @RequestParam(name = "shopToken", required = false) String shopToken,
    @RequestParam(name = "keyword", required = false) String keyword,
    @RequestParam(name = "page", required = false) Integer page,
    @RequestParam(name = "size", required = false) Integer size
  ) {
    return run(() -> publicShopSvc.queryOrders(code, yqm, uid, shopToken, keyword, page, size));
  }

  @PostMapping("/order/sync")
  public Resp<Map<String, Object>> syncOrder(@RequestBody(required = false) PublicShopOrderActionReq req) {
    return run(() -> publicShopSvc.syncOrder(req));
  }

  @PostMapping("/order/retry")
  public Resp<Map<String, Object>> retryOrder(@RequestBody(required = false) PublicShopOrderActionReq req) {
    return run(() -> publicShopSvc.retryOrder(req));
  }

  @GetMapping("/order/status")
  public Resp<Map<String, Object>> orderStatus(
    @RequestParam(name = "code", required = false) String code,
    @RequestParam(name = "yqm", required = false) String yqm,
    @RequestParam(name = "uid", required = false) Integer uid,
    @RequestParam(name = "shopToken", required = false) String shopToken,
    @RequestParam(name = "queryToken", required = false) String queryToken,
    @RequestParam(name = "outTradeNo") String outTradeNo
  ) {
    return run(() -> publicShopSvc.orderStatus(code, yqm, uid, shopToken, queryToken, outTradeNo));
  }

  @RequestMapping(
    value = "/notify_url.php",
    method = { RequestMethod.GET, RequestMethod.POST },
    produces = MediaType.TEXT_PLAIN_VALUE
  )
  public String notify(@RequestParam Map<String, String> queryParams) {
    return publicShopSvc.notifyCallback(queryParams == null ? Collections.emptyMap() : queryParams);
  }

  @GetMapping(value = "/return_url.php", produces = "text/html;charset=UTF-8")
  public String payReturn(@RequestParam Map<String, String> queryParams, HttpServletRequest request) {
    Map<String, String> safeParams = queryParams == null ? Collections.emptyMap() : queryParams;
    return publicShopSvc.returnPage(
      safeParams,
      fallbackShopUrl(request, safeParams)
    );
  }

  private String fallbackShopUrl(HttpServletRequest request, Map<String, String> queryParams) {
    String base = baseUrl(request) + "/shop/";
    List<String> params = new ArrayList<>();
    addQueryParam(params, "yqm", pickParam(queryParams, request, "yqm"));
    addQueryParam(params, "code", pickParam(queryParams, request, "code"));
    addQueryParam(params, "uid", pickParam(queryParams, request, "uid"));
    if (params.isEmpty()) {
      return base;
    }
    return base + "?" + String.join("&", params);
  }

  private String pickParam(Map<String, String> queryParams, HttpServletRequest request, String key) {
    String fromMap = trim(queryParams == null ? null : queryParams.get(key));
    if (fromMap != null) {
      return fromMap;
    }
    return trim(request.getParameter(key));
  }

  private void addQueryParam(List<String> params, String key, String value) {
    if (value == null || value.isBlank()) {
      return;
    }
    params.add(key + "=" + URLEncoder.encode(value, StandardCharsets.UTF_8));
  }

  private String trim(String value) {
    if (value == null) {
      return null;
    }
    String text = value.trim();
    return text.isEmpty() ? null : text;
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
