package com.qingka.minimal.wkgl.ljxd.controller;

import com.qingka.minimal.config.AuthGate;
import com.qingka.minimal.security.LoginSes;
import com.qingka.minimal.wkgl.ljxd.dto.LegacyResult;
import com.qingka.minimal.wkgl.ljxd.dto.OrderBatchQueryRequest;
import com.qingka.minimal.wkgl.ljxd.dto.OrderClassListRequest;
import com.qingka.minimal.wkgl.ljxd.dto.OrderFavoriteToggleRequest;
import com.qingka.minimal.wkgl.ljxd.dto.OrderProgressRequest;
import com.qingka.minimal.wkgl.ljxd.dto.OrderQueryRequest;
import com.qingka.minimal.wkgl.ljxd.dto.OrderRepairRequest;
import com.qingka.minimal.wkgl.ljxd.dto.OrderSubmitRequest;
import com.qingka.minimal.wkgl.ljxd.service.LjxdService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController("wkglLjxdCtl")
@RequestMapping({ "/api/wkgl/ljxd", "/api/order" })
public class LjxdController {
  private final LjxdService orderService;

  public LjxdController(LjxdService orderService) {
    this.orderService = orderService;
  }

  @PostMapping("/getfenlei")
  public LegacyResult getFenlei(HttpServletRequest request) {
    Integer uid = resolveUid(request);
    if (uid == null) return unauthorized();
    return orderService.getFenleiList(uid);
  }

  @PostMapping("/getclassfl")
  public LegacyResult getClassByFenlei(
    @RequestBody(required = false) OrderClassListRequest request,
    HttpServletRequest httpRequest
  ) {
    Integer uid = resolveUid(httpRequest);
    if (uid == null) return unauthorized();
    return orderService.getClassList(uid, request);
  }

  @PostMapping("/getclass_pl")
  public LegacyResult getClassForBatch(HttpServletRequest request) {
    Integer uid = resolveUid(request);
    if (uid == null) return unauthorized();
    return orderService.getClassListForBatch(uid);
  }

  @PostMapping("/getclass_common")
  public LegacyResult getCommonClassList(
    @RequestBody(required = false) java.util.Map<String, Object> payload,
    HttpServletRequest request
  ) {
    Integer uid = resolveUid(request);
    if (uid == null) return unauthorized();
    Integer limit = null;
    if (payload != null) {
      Object raw = payload.get("limit");
      if (raw != null) {
        try {
          limit = Integer.parseInt(String.valueOf(raw));
        } catch (Exception ignored) {
          limit = null;
        }
      }
    }
    return orderService.getCommonClassList(uid, limit);
  }

  @PostMapping("/favorite/list")
  public LegacyResult getFavoriteCidList(HttpServletRequest request) {
    Integer uid = resolveUid(request);
    if (uid == null) return unauthorized();
    return orderService.getFavoriteCidList(uid);
  }

  @PostMapping("/favorite/toggle")
  public LegacyResult toggleFavorite(
    @RequestBody(required = false) OrderFavoriteToggleRequest request,
    HttpServletRequest httpRequest
  ) {
    Integer uid = resolveUid(httpRequest);
    if (uid == null) return unauthorized();
    return orderService.toggleFavorite(uid, request);
  }

  @PostMapping("/get")
  public LegacyResult queryCourses(@RequestBody(required = false) OrderQueryRequest request, HttpServletRequest httpRequest) {
    Integer uid = resolveUid(httpRequest);
    if (uid == null) return unauthorized();
    return orderService.queryCourses(uid, request);
  }

  @PostMapping("/get_batch")
  public LegacyResult queryCoursesBatch(
    @RequestBody(required = false) OrderBatchQueryRequest request,
    HttpServletRequest httpRequest
  ) {
    Integer uid = resolveUid(httpRequest);
    if (uid == null) return unauthorized();
    return orderService.queryCoursesBatch(uid, request);
  }

  @PostMapping("/ai_revise")
  public LegacyResult aiRevise(@RequestBody(required = false) java.util.Map<String, Object> payload, HttpServletRequest httpRequest) {
    Integer uid = resolveUid(httpRequest);
    if (uid == null) return unauthorized();
    String text = payload == null ? "" : String.valueOf(payload.getOrDefault("text", ""));
    return orderService.aiRevise(uid, text);
  }

  @PostMapping("/add")
  public LegacyResult addOrder(@RequestBody(required = false) OrderSubmitRequest request, HttpServletRequest httpRequest) {
    Integer uid = resolveUid(httpRequest);
    if (uid == null) return unauthorized();
    return orderService.addOrder(uid, request);
  }

  @PostMapping("/progress")
  public LegacyResult queryProgress(
    @RequestBody(required = false) OrderProgressRequest request,
    HttpServletRequest httpRequest
  ) {
    Integer uid = resolveUid(httpRequest);
    if (uid == null) return unauthorized();
    return orderService.queryProgress(uid, request);
  }

  @PostMapping("/repair")
  public LegacyResult repairOrder(@RequestBody(required = false) OrderRepairRequest request, HttpServletRequest httpRequest) {
    Integer uid = resolveUid(httpRequest);
    if (uid == null) return unauthorized();
    return orderService.repairOrder(uid, request);
  }

  private Integer resolveUid(HttpServletRequest request) {
    LoginSes session = (LoginSes) request.getAttribute(AuthGate.LOGIN_SESSION_ATTR);
    return session == null ? null : session.getUserId();
  }

  private LegacyResult unauthorized() {
    return new LegacyResult(401, "Unauthorized", null);
  }
}
