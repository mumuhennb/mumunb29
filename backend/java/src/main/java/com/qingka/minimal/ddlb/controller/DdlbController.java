package com.qingka.minimal.ddlb.controller;

import com.qingka.minimal.common.Code;
import com.qingka.minimal.common.Resp;
import com.qingka.minimal.config.AuthGate;
import com.qingka.minimal.ddlb.service.DdlbService;
import com.qingka.minimal.security.LoginSes;
import jakarta.servlet.http.HttpServletRequest;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Function;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping({ "/api/ddlb", "/api/system/dingdan", "/api/system/legacy-dingdan" })
public class DdlbController {
  private final DdlbService ddlbService;

  public DdlbController(DdlbService ddlbService) {
    this.ddlbService = ddlbService;
  }

  @GetMapping({ "/class-options", "/options/class" })
  public Resp<Object> classOptions(HttpServletRequest request) {
    return withUid(request, uid -> ddlbService.classOptions(uid));
  }

  @PostMapping({ "/orderlist", "/orderlistfl" })
  public Resp<Object> orderList(@RequestBody(required = false) Map<String, Object> payload, HttpServletRequest request) {
    return withUid(request, uid -> ddlbService.orderList(uid, toMap(payload)));
  }

  @PostMapping({ "/status-order", "/status_order" })
  public Resp<Object> statusOrder(@RequestBody(required = false) Map<String, Object> payload, HttpServletRequest request) {
    return withUid(request, uid -> ddlbService.statusOrder(uid, toMap(payload)));
  }

  @PostMapping({ "/batch-sync", "/plzt" })
  public Resp<Object> batchSync(@RequestBody(required = false) Map<String, Object> payload, HttpServletRequest request) {
    return withUid(request, uid -> ddlbService.batchSync(uid, toMap(payload)));
  }

  @PostMapping({ "/batch-resubmit", "/plbs" })
  public Resp<Object> batchResubmit(@RequestBody(required = false) Map<String, Object> payload, HttpServletRequest request) {
    return withUid(request, uid -> ddlbService.batchResubmit(uid, toMap(payload)));
  }

  @PostMapping({ "/batch-delete", "/sc", "/pldel" })
  public Resp<Object> batchDelete(@RequestBody(required = false) Map<String, Object> payload, HttpServletRequest request) {
    return withUid(request, uid -> ddlbService.batchDelete(uid, toMap(payload)));
  }

  @PostMapping({ "/uporder" })
  public Resp<Object> uporder(@RequestBody(required = false) Map<String, Object> payload, HttpServletRequest request) {
    return withUid(request, uid -> ddlbService.syncOrderManual(uid, toInt(payload, "oid")));
  }

  @PostMapping({ "/bs" })
  public Resp<Object> bs(@RequestBody(required = false) Map<String, Object> payload, HttpServletRequest request) {
    return withUid(request, uid -> ddlbService.resubmitOrderManual(uid, toInt(payload, "oid")));
  }

  @PostMapping({ "/stop" })
  public Resp<Object> stop(@RequestBody(required = false) Map<String, Object> payload, HttpServletRequest request) {
    return withUid(request, uid -> ddlbService.stopOrder(uid, toInt(payload, "oid")));
  }

  @PostMapping({ "/youxian" })
  public Resp<Object> youxian(@RequestBody(required = false) Map<String, Object> payload, HttpServletRequest request) {
    return withUid(request, uid -> ddlbService.priorityOrder(uid, toInt(payload, "oid")));
  }

  @PostMapping({ "/fankui" })
  public Resp<Object> fankui(@RequestBody(required = false) Map<String, Object> payload, HttpServletRequest request) {
    return withUid(request, uid -> ddlbService.feedback(uid, toMap(payload)));
  }

  @PostMapping({ "/gaimi" })
  public Resp<Object> gaimi(@RequestBody(required = false) Map<String, Object> payload, HttpServletRequest request) {
    return withUid(request, uid -> ddlbService.changePassword(uid, toMap(payload)));
  }

  @PostMapping({ "/duijie" })
  public Resp<Object> duijie(@RequestBody(required = false) Map<String, Object> payload, HttpServletRequest request) {
    return withUid(request, uid -> ddlbService.redock(uid, toInt(payload, "oid")));
  }

  @PostMapping({ "/cha-logwk", "/cha_logwk" })
  public Resp<Object> chaLogwk(@RequestBody(required = false) Map<String, Object> payload, HttpServletRequest request) {
    return withUid(request, uid -> ddlbService.runLog(uid, toInt(payload, "oid")));
  }

  @PostMapping({ "/order-trace", "/run-trace", "/cha-order-trace" })
  public Resp<Object> orderTrace(@RequestBody(required = false) Map<String, Object> payload, HttpServletRequest request) {
    return withUid(request, uid -> ddlbService.orderTrace(uid, toInt(payload, "oid")));
  }

  @PostMapping({ "/cha-zhs-log", "/cha_zhs_log" })
  public Resp<Object> chaZhsLog(@RequestBody(required = false) Map<String, Object> payload, HttpServletRequest request) {
    return withUid(request, uid -> ddlbService.zhsLog(uid, toInt(payload, "oid")));
  }

  @PostMapping({ "/yjy-study-log", "/yjy_study_log" })
  public Resp<Object> yjyStudyLog(@RequestBody(required = false) Map<String, Object> payload, HttpServletRequest request) {
    return withUid(request, uid -> ddlbService.yjyStudyLog(uid, toInt(payload, "oid")));
  }

  @PostMapping({ "/submit-gongdan", "/submit_gongdan" })
  public Resp<Object> submitGongdan(@RequestBody(required = false) Map<String, Object> payload, HttpServletRequest request) {
    return withUid(request, uid -> ddlbService.submitTicket(uid, toMap(payload)));
  }

  @PostMapping({ "/getname" })
  public Resp<Object> getname(@RequestBody(required = false) Map<String, Object> payload, HttpServletRequest request) {
    return withUid(request, uid -> ddlbService.getProjectOptions(uid, toInt(payload, "oid")));
  }

  @PostMapping({ "/editname" })
  public Resp<Object> editname(@RequestBody(required = false) Map<String, Object> payload, HttpServletRequest request) {
    return withUid(request, uid -> ddlbService.switchProject(uid, toMap(payload)));
  }

  @PostMapping({ "/dispatch" })
  public Resp<Object> dispatch(
    @RequestParam(value = "act", required = false) String act,
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    return withUid(request, (uid, ignored) -> {
      String action = act == null ? "" : act.trim();
      Map<String, Object> body = toMap(payload);
      return switch (action) {
        case "orderlist", "orderlistfl" -> ddlbService.orderList(uid, body);
        case "status_order" -> ddlbService.statusOrder(uid, body);
        case "plzt" -> ddlbService.batchSync(uid, body);
        case "plbs" -> ddlbService.batchResubmit(uid, body);
        case "sc", "pldel" -> ddlbService.batchDelete(uid, body);
        case "uporder" -> ddlbService.syncOrderManual(uid, toInt(body, "oid"));
        case "bs" -> ddlbService.resubmitOrderManual(uid, toInt(body, "oid"));
        case "stop" -> ddlbService.stopOrder(uid, toInt(body, "oid"));
        case "youxian" -> ddlbService.priorityOrder(uid, toInt(body, "oid"));
        case "fankui" -> ddlbService.feedback(uid, body);
        case "gaimi" -> ddlbService.changePassword(uid, body);
        case "duijie" -> ddlbService.redock(uid, toInt(body, "oid"));
        case "cha_logwk" -> ddlbService.runLog(uid, toInt(body, "oid"));
        case "order_trace", "run_trace", "cha_order_trace" -> ddlbService.orderTrace(uid, toInt(body, "oid"));
        case "cha_zhs_log" -> ddlbService.zhsLog(uid, toInt(body, "oid"));
        case "yjy_study_log" -> ddlbService.yjyStudyLog(uid, toInt(body, "oid"));
        case "getname" -> ddlbService.getProjectOptions(uid, toInt(body, "oid"));
        case "editname" -> ddlbService.switchProject(uid, body);
        default -> {
          Map<String, Object> fail = new LinkedHashMap<>();
          fail.put("code", -1);
          fail.put("msg", "unknown act");
          yield fail;
        }
      };
    });
  }

  private Resp<Object> withUid(HttpServletRequest request, Function<Integer, Object> action) {
    Integer uid = resolveUid(request);
    if (uid == null) {
      return Resp.fail(Code.UNAUTHORIZED, "Unauthorized");
    }
    try {
      return Resp.success(action.apply(uid));
    } catch (RuntimeException ex) {
      return Resp.fail(Code.ERROR, safeMessage(ex));
    }
  }

  private Resp<Object> withUid(HttpServletRequest request, BiFunction<Integer, Void, Object> action) {
    Integer uid = resolveUid(request);
    if (uid == null) {
      return Resp.fail(Code.UNAUTHORIZED, "Unauthorized");
    }
    try {
      return Resp.success(action.apply(uid, null));
    } catch (RuntimeException ex) {
      return Resp.fail(Code.ERROR, safeMessage(ex));
    }
  }

  private Integer resolveUid(HttpServletRequest request) {
    Object attr = request.getAttribute(AuthGate.LOGIN_SESSION_ATTR);
    if (attr instanceof LoginSes ses) {
      return ses.getUserId();
    }
    return null;
  }

  private String safeMessage(RuntimeException ex) {
    if (ex == null || ex.getMessage() == null || ex.getMessage().isBlank()) {
      return "request failed";
    }
    return ex.getMessage();
  }

  private Map<String, Object> toMap(Map<String, Object> payload) {
    return payload == null ? new LinkedHashMap<>() : new LinkedHashMap<>(payload);
  }

  private Integer toInt(Map<String, Object> payload, String key) {
    if (payload == null || key == null) return null;
    Object raw = payload.get(key);
    if (raw == null) return null;
    if (raw instanceof Number number) return number.intValue();
    try {
      String text = String.valueOf(raw).trim();
      if (text.isEmpty()) return null;
      return Integer.parseInt(text);
    } catch (Exception ignored) {
      return null;
    }
  }
}
