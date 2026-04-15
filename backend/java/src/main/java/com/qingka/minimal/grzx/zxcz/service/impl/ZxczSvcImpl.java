package com.qingka.minimal.grzx.zxcz.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.qingka.common.exception.BizException;
import com.qingka.minimal.grzx.zxcz.mapper.ZxczMap;
import com.qingka.minimal.grzx.zxcz.service.ZxczSvc;
import com.qingka.minimal.service.WangkeLogSvc;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.DigestUtils;

@Service
public class ZxczSvcImpl implements ZxczSvc {
  private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
  private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
  private static final DateTimeFormatter NO = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
  private static final String LOG_ONLINE = "\u5728\u7ebf\u5145\u503c";
  private static final String LOG_KAMI = "\u5361\u5bc6\u5145\u503c";
  private static final String LOG_ACTIVITY_GIFT = "\u6d3b\u52a8\u8d60\u9001";
  private static final String BIZ_TYPE_SHOP = "shop";
  private static final String BIZ_TYPE_ZXCZ = "zxcz";
  private static final String TYPE_KAMI = "\u5361\u5bc6";
  private static final int EXPORT_MAX_ROWS = 5000;
  private static final Duration HTTP_CONNECT_TIMEOUT = Duration.ofSeconds(8);
  private static final Duration HTTP_READ_TIMEOUT = Duration.ofSeconds(10);
  private static final Pattern PAY_PATH_PATTERN = Pattern.compile(
    "((?:https?://[^\"'\\s>]+)?/[^\"'\\s>]*?/pay/[A-Za-z0-9]+(?:\\?[^\"'\\s>]*)?)"
  );
  private static final Pattern ORDER_ID_PATTERN = Pattern.compile("order_id\\s*[:=]\\s*['\\\"]([A-Za-z0-9]+)['\\\"]");
  private static final Pattern ORDER_JSON_PATTERN = Pattern.compile("\"order_id\"\\s*:\\s*\"([A-Za-z0-9]+)\"");

  private final ZxczMap zxczMap;
  private final ObjectMapper om;
  private final WangkeLogSvc wangkeLogSvc;
  private volatile Boolean hasPayBizTypeColumn;
  private volatile Boolean hasPayActivityHitColumn;
  private volatile Boolean hasPayRepairAuditColumns;

  public ZxczSvcImpl(ZxczMap zxczMap, ObjectMapper om, WangkeLogSvc wangkeLogSvc) {
    this.zxczMap = zxczMap;
    this.om = om;
    this.wangkeLogSvc = wangkeLogSvc;
  }

  @Override
  public Map<String, Object> overview(Integer uid) {
    Map<String, Object> user = requireUser(uid);
    Map<String, Object> act = activity(uid);
    boolean admin = hasSuperRole(uid);
    boolean onlineAllowed = hasOnlineRechargePermission(user);

    Map<String, Object> u = new LinkedHashMap<>();
    u.put("uid", toI(user.get("uid"), 0));
    u.put("uuid", toI(user.get("uuid"), 0));
    u.put("user", txt(user.get("user")));
    u.put("money", money(toD(user.get("money"))));
    u.put("czAuth", toI(user.get("cz_auth"), 0));
    u.put("isAdmin", admin);

    Map<String, Object> th = new LinkedHashMap<>();
    th.put("open", bool(act.get("open")));
    th.put("count", toI(act.get("count"), 0));
    th.put("participated", bool(act.get("participated")));

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("siteName", conf("sitename", ""));
    out.put("minPay", toD(conf("zdpay", "1")).doubleValue());
    out.put("isAlipay", confB("is_alipay", true));
    out.put("isWxpay", confB("is_wxpay", true));
    out.put("isQqpay", confB("is_qqpay", false));
    out.put("hasPayMethod", confB("is_alipay", true) || confB("is_wxpay", true) || confB("is_qqpay", false));
    out.put("onlineRechargeAllowed", onlineAllowed);
    out.put("onlineRechargeReason", onlineAllowed ? "" : onlineRechargeDeniedReason(user));
    out.put("user", u);
    out.put("parent", buildParentInfo(user));
    out.put("thursday", th);
    out.put("activity", act);
    out.put("orders", new ArrayList<>());
    return out;
  }

  @Override
  public Map<String, Object> listOrders(
    Integer uid,
    Integer page,
    Integer size,
    Integer status,
    String keyword,
    String uidKeyword,
    String startAt,
    String endAt
  ) {
    requireUser(uid);
    boolean admin = hasSuperRole(uid);
    int safePage = Math.max(page == null ? 1 : page, 1);
    int safeSize = Math.min(Math.max(size == null ? 20 : size, 1), 100);
    int offset = (safePage - 1) * safeSize;
    OrderQueryContext query = buildOrderQueryContext(uid, admin, status, keyword, uidKeyword, startAt, endAt);

    Long totalRaw = zxczMap.queryForObject("SELECT COUNT(*)" + query.fromSql, Long.class, query.args.toArray());
    long total = totalRaw == null ? 0L : totalRaw;
    List<Map<String, Object>> rows = new ArrayList<>();
    if (total > 0) {
      List<Object> pageArgs = new ArrayList<>(query.args);
      pageArgs.add(offset);
      pageArgs.add(safeSize);
      rows =
        zxczMap.queryForList(
          "SELECT p.oid,p.out_trade_no,p.type,p.uid,COALESCE(u.user,'') AS user_name,p.name,p.money,p.money2,p.addtime,p.endtime,p.status"
            + activityHitSelectExpr("p.")
            + repairAuditSelectExpr("p.")
            + query.fromSql
            + " ORDER BY p.oid DESC LIMIT ?, ?",
          pageArgs.toArray()
        );
    }

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("list", buildOrderList(rows, admin));
    out.put("total", total);
    out.put("page", safePage);
    out.put("size", safeSize);
    return out;
  }

  @Override
  public Map<String, Object> exportOrders(
    Integer uid,
    Integer status,
    String keyword,
    String uidKeyword,
    String startAt,
    String endAt
  ) {
    requireUser(uid);
    boolean admin = hasSuperRole(uid);
    OrderQueryContext query = buildOrderQueryContext(uid, admin, status, keyword, uidKeyword, startAt, endAt);
    List<Object> args = new ArrayList<>(query.args);
    args.add(EXPORT_MAX_ROWS);
    List<Map<String, Object>> rows =
      zxczMap.queryForList(
        "SELECT p.oid,p.out_trade_no,p.type,p.uid,COALESCE(u.user,'') AS user_name,p.name,p.money,p.money2,p.addtime,p.endtime,p.status"
          + activityHitSelectExpr("p.")
          + repairAuditSelectExpr("p.")
          + query.fromSql
          + " ORDER BY p.oid DESC LIMIT ?",
        args.toArray()
      );

    String csv = buildOrderCsv(buildOrderList(rows, admin), admin);
    Map<String, Object> out = new LinkedHashMap<>();
    out.put("fileName", "zxcz-orders-" + LocalDate.now(ZONE) + ".csv");
    out.put("csv", csv);
    out.put("count", rows.size());
    return out;
  }

  @Override
  @Transactional
  public Map<String, Object> createOrder(Integer uid, BigDecimal money, String clientIp, String host) {
    Map<String, Object> user = requireUser(uid);
    assertOnlineRechargeAllowed(user);
    BigDecimal m = amt(money);
    BigDecimal min = amt(toD(conf("zdpay", "1")));
    if (m.compareTo(min) < 0) throw new BizException(400, "\u5728\u7ebf\u5145\u503c\u6700\u4f4e " + money(min));
    if (!confB("zxczkg", true)) throw new BizException(400, "\u5728\u7ebf\u5145\u503c\u5df2\u5173\u95ed");
    int rc = count(
      "SELECT COUNT(*) FROM qingka_wangke_pay WHERE uid=? AND addtime>=DATE_SUB(NOW(), INTERVAL 60 SECOND)" + nonShopPayClause(""),
      uid
    );
    if (rc >= 3) throw new BizException(400, "\u64cd\u4f5c\u9891\u7e41");

    String no = outNo();
    String now = now();
    String ms = money(m);
    String name = "\u5728\u7ebf\u5145\u503c-" + ms;
    int n;
    if (hasPayBizTypeColumn()) {
      n =
        zxczMap.update(
          "INSERT INTO qingka_wangke_pay(out_trade_no,uid,num,name,money,ip,addtime,domain,status,payUser,biz_type) VALUES(?,?,?,?,?,?,?,?,0,?,?)",
          no,
          uid,
          ms,
          name,
          ms,
          safe(clientIp),
          now,
          safe(host),
          String.valueOf(uid),
          BIZ_TYPE_ZXCZ
        );
    } else {
      n =
        zxczMap.update(
          "INSERT INTO qingka_wangke_pay(out_trade_no,uid,num,name,money,ip,addtime,domain,status,payUser) VALUES(?,?,?,?,?,?,?,?,0,?)",
          no,
          uid,
          ms,
          name,
          ms,
          safe(clientIp),
          now,
          safe(host),
          String.valueOf(uid)
        );
    }
    if (n <= 0) throw new BizException(500, "\u521b\u5efa\u8ba2\u5355\u5931\u8d25");

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("out_trade_no", no);
    out.put("money", ms);
    out.put("name", name);
    return out;
  }

  @Override
  @Transactional
  public Map<String, Object> submitPay(Integer uid, String outTradeNo, String type, String baseUrl, String host) {
    ZxczSubmitContext ctx = prepareSubmitContext(uid, outTradeNo, type, baseUrl, host);
    String payUrl = ctx.submitUrl + "&" + q(ctx.formData);
    Map<String, Object> out = new LinkedHashMap<>();
    out.put("out_trade_no", ctx.outTradeNo);
    out.put("type", ctx.payType);
    out.put("submit_url", ctx.submitUrl);
    out.put("form_data", new LinkedHashMap<>(ctx.formData));
    out.put("pay_url", payUrl);
    return out;
  }

  @Override
  public Map<String, Object> qrcode(Integer uid, String outTradeNo, String type, String baseUrl, String host) {
    ZxczSubmitContext ctx = prepareSubmitContext(uid, outTradeNo, type, baseUrl, host);
    String location = submitAndGetRedirect(ctx.submitUrl, ctx.formData, ctx.requestOrigin);
    String gatewayOrderId = parseGatewayOrderId(location);
    if (gatewayOrderId == null) {
      throw new BizException(502, "\u652f\u4ed8\u5e73\u53f0\u672a\u8fd4\u56de\u6709\u6548\u8ba2\u5355");
    }
    zxczMap.update(
      "UPDATE qingka_wangke_pay SET trade_no=? WHERE oid=? AND uid=? AND status='0' AND (trade_no IS NULL OR trade_no='' OR trade_no LIKE 'GW:%')",
      gatewayTradeNo(gatewayOrderId),
      ctx.payOid,
      uid
    );

    Map<String, Object> qrcodeResp = postGatewayJson(ctx.origin + "/api/order/qrcode", Map.of("order_id", gatewayOrderId));
    Map<String, Object> statusResp = postGatewayJson(ctx.origin + "/api/order/status", Map.of("order_id", gatewayOrderId));
    Map<String, Object> qrcodeData = mapObj(qrcodeResp.get("data"));
    Map<String, Object> statusData = mapObj(statusResp.get("data"));

    String payUrl = trim(txt(qrcodeData.get("pay_url")));
    if (payUrl == null) payUrl = trim(txt(qrcodeData.get("url")));
    if (payUrl == null) payUrl = trim(txt(qrcodeResp.get("redirect")));
    if (payUrl == null) payUrl = location;

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("out_trade_no", ctx.outTradeNo);
    out.put("type", ctx.payType);
    out.put("amount", money(ctx.amount));
    out.put("gateway_order_id", gatewayOrderId);
    out.put("pay_url", toAbsoluteUrl(ctx.origin, payUrl));
    out.put("qrcode", txt(qrcodeData.get("qrcode")));
    out.put("qrcode_data", txt(qrcodeData.get("qrcode_data")));
    out.put("scheme", txt(qrcodeData.get("scheme")));
    out.put("gateway_status", toI(statusData.get("status"), 0));
    out.put("expire_time", toL(statusData.get("expire_time"), 0L));
    out.put("redirect", txt(qrcodeResp.get("redirect")));
    return out;
  }

  @Override
  @Transactional
  public Map<String, Object> queryStatus(Integer uid, String outTradeNo) {
    requireUser(uid);
    String no = trim(outTradeNo);
    if (no == null) throw new BizException(400, "Order number is required");
    Map<String, Object> row = loadPayRow(uid, no);
    if (row == null) throw new BizException(404, "Order not found");

    String gatewayOrderId = parseGatewayTradeNo(txt(row.get("trade_no")));
    int gatewayStatus = 0;
    boolean gatewayExpired = false;
    Map<String, Object> gatewayData = new LinkedHashMap<>();
    if (toI(row.get("status"), 0) != 1 && gatewayOrderId != null) {
      try {
        String api = trim(conf("epay_api", ""));
        if (api != null) {
          String origin = apiOrigin(apiBase(api));
          Map<String, Object> statusResp = postGatewayJson(origin + "/api/order/status", Map.of("order_id", gatewayOrderId));
          gatewayData = mapObj(statusResp.get("data"));
          gatewayStatus = toI(gatewayData.get("status"), 0);
          gatewayExpired = isGatewayExpired(gatewayStatus, gatewayData);
          if (isGatewayPaid(gatewayStatus, gatewayData)) {
            String now = now();
            BigDecimal amount = amt(toD(row.get("money")));
            int payOid = toI(row.get("oid"), 0);
            int u = zxczMap.update(
              "UPDATE qingka_wangke_pay SET status='1',endtime=?,trade_no=COALESCE(NULLIF(trade_no,''),?) WHERE oid=? AND uid=? AND status='0'",
              now,
              gatewayOrderId,
              payOid,
              uid
            );
            if (u > 0) {
              CreditResult credit = credit(uid, amount, payOid);
              zxczMap.update("UPDATE qingka_wangke_pay SET money2=? WHERE oid=? LIMIT 1", money(credit.creditedAmount), payOid);
            }
            row = loadPayRow(uid, no);
            if (row == null) throw new BizException(404, "Order not found");
          } else if (gatewayExpired) {
            int payOid = toI(row.get("oid"), 0);
            int u = zxczMap.update(
              "UPDATE qingka_wangke_pay SET status='3',endtime=? WHERE oid=? AND uid=? AND status='0'",
              now(),
              payOid,
              uid
            );
            if (u > 0) {
              row = loadPayRow(uid, no);
              if (row == null) throw new BizException(404, "Order not found");
            }
          }
        }
      } catch (Exception ignored) {}
    }

    boolean paid = toI(row.get("status"), 0) == 1;
    BigDecimal amount = amt(toD(row.get("money")));
    BigDecimal credited = paid ? amt(toD(row.get("money2"))) : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    if (credited.compareTo(BigDecimal.ZERO) <= 0) credited = amount;
    BigDecimal bonus = paid ? credited.subtract(amount).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("out_trade_no", txt(row.get("out_trade_no")));
    int orderStatus = toI(row.get("status"), 0);
    out.put("order_status", orderStatus);
    out.put("status_text", statusLabel(orderStatus));
    out.put("paid", paid);
    out.put("type", payLabel(txt(row.get("type"))));
    out.put("amount", money(amount));
    out.put("gift_amount", money(bonus));
    out.put("credited_amount", paid ? money(credited) : "0.00");
    out.put("gift_hit", paid && bonus.compareTo(BigDecimal.ZERO) > 0);
    out.put("trade_no", txt(row.get("trade_no")));
    out.put("gateway_order_id", gatewayOrderId == null ? "" : gatewayOrderId);
    out.put("gateway_status", gatewayStatus);
    out.put("addtime", txt(row.get("addtime")));
    out.put("endtime", txt(row.get("endtime")));
    String statusMessage;
    if (paid) {
      statusMessage = "\u5145\u503c\u6210\u529f\uff0c\u5230\u8d26 " + money(credited);
    } else if (orderStatus == 3 || gatewayExpired) {
      statusMessage = "\u8ba2\u5355\u5df2\u8fc7\u671f\uff0c\u8bf7\u91cd\u65b0\u4e0b\u5355";
    } else if (orderStatus == 2) {
      statusMessage = "\u8ba2\u5355\u5df2\u53d6\u6d88";
    } else {
      statusMessage = "\u7b49\u5f85\u652f\u4ed8";
    }
    out.put("message", statusMessage);
    return out;
  }

  @Override
  @Transactional
  public Map<String, Object> repairOrder(Integer uid, String outTradeNo, String reason) {
    requireUser(uid);
    if (!hasSuperRole(uid)) {
      throw new BizException(403, "Admin only");
    }
    String no = trim(outTradeNo);
    if (no == null) {
      throw new BizException(400, "Order number is required");
    }

    Map<String, Object> row = loadPayRowAny(no);
    if (row == null) {
      throw new BizException(404, "Order not found");
    }
    int status = toI(row.get("status"), 0);
    BigDecimal amount = amt(toD(row.get("money")));
    BigDecimal credited = amt(toD(row.get("money2")));
    int targetUid = toI(row.get("uid"), 0);
    if (targetUid <= 0) {
      throw new BizException(400, "Invalid order user");
    }
    String repairReason = trim(reason);
    if (repairReason == null) {
      repairReason = "\u7ba1\u7406\u5458\u624b\u52a8\u8865\u5355";
    } else if (repairReason.length() > 200) {
      repairReason = repairReason.substring(0, 200);
    }

    if (status != 1) {
      String markTradeNo = trim(txt(row.get("trade_no")));
      if (markTradeNo == null) {
        markTradeNo = "MANUAL:" + outNo();
      }
      int payOid = toI(row.get("oid"), 0);
      int changed;
      String now = now();
      if (hasPayRepairAuditColumns()) {
        changed = zxczMap.update(
          "UPDATE qingka_wangke_pay SET status='1',endtime=?,trade_no=?,repair_uid=?,repair_reason=?,repair_time=? WHERE oid=? AND status<>'1'",
          now,
          markTradeNo,
          uid,
          repairReason,
          now,
          payOid
        );
      } else {
        changed = zxczMap.update(
          "UPDATE qingka_wangke_pay SET status='1',endtime=?,trade_no=? WHERE oid=? AND status<>'1'",
          now,
          markTradeNo,
          payOid
        );
      }
      if (changed > 0) {
        CreditResult credit = credit(targetUid, amount, payOid);
        credited = credit.creditedAmount;
        zxczMap.update("UPDATE qingka_wangke_pay SET money2=? WHERE oid=? LIMIT 1", money(credited), payOid);
        writeLog(
          targetUid,
          "\u624b\u52a8\u8865\u5355",
          "\u7ba1\u7406\u5458\u624b\u52a8\u8865\u5355\u5230\u8d26 " + money(credited) + "\uff0c\u539f\u56e0\uff1a" + repairReason,
          credited
        );
      }
    }

    row = loadPayRowAny(no);
    if (row == null) {
      throw new BizException(404, "Order not found");
    }
    int finalStatus = toI(row.get("status"), 0);
    credited = amt(toD(row.get("money2")));
    if (credited.compareTo(BigDecimal.ZERO) <= 0) {
      credited = amount;
    }

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("out_trade_no", txt(row.get("out_trade_no")));
    out.put("order_status", finalStatus);
    out.put("status_text", statusLabel(finalStatus));
    out.put("paid", finalStatus == 1);
    out.put("amount", money(amount));
    out.put("credited_amount", finalStatus == 1 ? money(credited) : "0.00");
    out.put("message", finalStatus == 1 ? "\u8865\u5355\u6210\u529f\uff0c\u8ba2\u5355\u5df2\u5230\u8d26" : "\u8ba2\u5355\u5f53\u524d\u4e0d\u53ef\u8865");
    return out;
  }

  @Override
  public Map<String, Object> verifyKami(Integer uid, String kamiCode) {
    requireUser(uid);
    expireKami();
    String code = trim(kamiCode);
    if (code == null) throw new BizException(400, "\u8bf7\u8f93\u5165\u5145\u503c\u5361\u5bc6");

    List<Map<String, Object>> rows = zxczMap.queryForList("SELECT id,code,price,status,onlynum,addtime FROM qingka_wangke_kami WHERE code=? LIMIT 1", code);
    if (rows.isEmpty()) throw new BizException(400, "\u5361\u5bc6\u4e0d\u5b58\u5728");
    Map<String, Object> k = rows.get(0);
    String st = txt(k.get("status"));
    if (!"1".equals(st)) {
      if ("2".equals(st)) throw new BizException(400, "\u5361\u5bc6\u5df2\u8fc7\u671f");
      throw new BizException(400, "\u5361\u5bc6\u5df2\u88ab\u4f7f\u7528");
    }
    kamiLimit(uid, k);

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("code", 2);
    out.put("msg", "\u5361\u5bc6\u53ef\u7528");
    out.put("price", money(toD(k.get("price"))));
    return out;
  }

  @Override
  @Transactional
  public Map<String, Object> redeemKami(Integer uid, String kamiCode, String clientIp, String host) {
    Map<String, Object> u = requireUser(uid);
    expireKami();
    String code = trim(kamiCode);
    if (code == null) throw new BizException(400, "\u8bf7\u8f93\u5165\u5145\u503c\u5361\u5bc6");

    List<Map<String, Object>> rows = zxczMap.queryForList("SELECT id,code,price,status,onlynum,addtime FROM qingka_wangke_kami WHERE code=? LIMIT 1 FOR UPDATE", code);
    if (rows.isEmpty()) throw new BizException(400, "\u5361\u5bc6\u4e0d\u5b58\u5728");
    Map<String, Object> k = rows.get(0);
    String st = txt(k.get("status"));
    if (!"1".equals(st)) {
      if ("2".equals(st)) throw new BizException(400, "\u5361\u5bc6\u5df2\u8fc7\u671f");
      throw new BizException(400, "\u5361\u5bc6\u5df2\u88ab\u4f7f\u7528");
    }
    kamiLimit(uid, k);

    BigDecimal p = amt(toD(k.get("price")));
    String now = now();
    int lock = zxczMap.update("UPDATE qingka_wangke_kami SET status='0',`user`=?,user_uid=?,usetime=? WHERE id=? AND status='1'", txt(u.get("user")), uid, now, toI(k.get("id"), 0));
    if (lock <= 0) throw new BizException(409, "\u5361\u5bc6\u5df2\u88ab\u4f7f\u7528");

    zxczMap.update("UPDATE qingka_wangke_user SET money=CAST(IFNULL(money,0) AS DECIMAL(16,3)) + ?, zcz=CAST(IFNULL(zcz,0) AS DECIMAL(16,3)) + ? WHERE uid=? LIMIT 1", p, p, uid);
    if (hasPayBizTypeColumn()) {
      zxczMap.update(
        "INSERT INTO qingka_wangke_pay(out_trade_no,status,type,uid,num,addtime,endtime,name,money,ip,domain,payUser,biz_type) VALUES(?,1,?,?,?,?,?,?,?,?,?,?,?)",
        code,
        TYPE_KAMI,
        uid,
        money(p),
        now,
        now,
        "\u5361\u5bc6\u5145\u503c-" + money(p),
        money(p),
        safe(clientIp),
        safe(host),
        String.valueOf(uid),
        BIZ_TYPE_ZXCZ
      );
    } else {
      zxczMap.update(
        "INSERT INTO qingka_wangke_pay(out_trade_no,status,type,uid,num,addtime,endtime,name,money,ip,domain,payUser) VALUES(?,1,?,?,?,?,?,?,?,?,?,?)",
        code,
        TYPE_KAMI,
        uid,
        money(p),
        now,
        now,
        "\u5361\u5bc6\u5145\u503c-" + money(p),
        money(p),
        safe(clientIp),
        safe(host),
        String.valueOf(uid)
      );
    }
    writeLog(uid, LOG_KAMI, "\u5361\u5bc6\u5145\u503c\u6210\u529f\uff0c\u5230\u8d26 " + money(p), p);

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("msg", "\u5145\u503c\u6210\u529f");
    out.put("price", money(p));
    out.put("money", money(toD(zxczMap.queryForObject("SELECT money FROM qingka_wangke_user WHERE uid=? LIMIT 1", Object.class, uid))));
    return out;
  }

  @Override
  @Transactional
  public String notifyCallback(Map<String, String> queryParams) {
    return cb(queryParams).ok ? "success" : "fail";
  }

  @Override
  @Transactional
  public String returnPage(Map<String, String> queryParams, String payPageUrl) {
    Result r = cb(queryParams);
    String url = trim(payPageUrl);
    if (url == null) url = "/#/grzx/zxcz";
    String title = r.ok ? "\u652f\u4ed8\u7ed3\u679c" : "\u652f\u4ed8\u5931\u8d25";
    return "<!DOCTYPE html><html lang=\"zh-CN\"><head><meta charset=\"utf-8\"><title>" + title + "</title></head><body>"
      + "<div style=\"font-family:Arial,Helvetica,sans-serif;padding:24px;line-height:1.8;\"><h3>" + title + "</h3><p>" + h(r.msg) + "</p>"
      + "<a href=\"" + h(url) + "\">\u8fd4\u56de\u5145\u503c\u9875\u9762</a><p style=\"color:#666\">1.5 \u79d2\u540e\u81ea\u52a8\u8fd4\u56de...</p></div>"
      + "<script>setTimeout(function(){location.href='" + js(url) + "';},1500);</script></body></html>";
  }

  private Result cb(Map<String, String> p) {
    if (p == null || p.isEmpty()) return Result.no("\u53c2\u6570\u4e3a\u7a7a");
    String outNo = trim(p.get("out_trade_no"));
    String st = trim(p.get("trade_status"));
    String sign = trim(p.get("sign"));
    String ms = trim(p.get("money"));
    if (outNo == null || st == null || sign == null || ms == null) return Result.no("\u53c2\u6570\u7f3a\u5931");
    if (!Objects.equals(st, "TRADE_SUCCESS") && !Objects.equals(st, "TRADE_FINISHED")) return Result.no("Payment not completed");

    String key = trim(conf("epay_key", ""));
    if (key == null || !verify(p, sign, key)) return Result.no("\u7b7e\u540d\u6821\u9a8c\u5931\u8d25");

    List<Map<String, Object>> rows = zxczMap.queryForList(
      "SELECT oid,out_trade_no,uid,money,status,type" + bizTypeSelectExpr("") + " FROM qingka_wangke_pay WHERE out_trade_no=?" + nonShopPayClause("") + " ORDER BY oid DESC LIMIT 1",
      outNo
    );
    if (rows.isEmpty()) {
      if (hasPayBizTypeColumn()) {
        int shopCount = count("SELECT COUNT(*) FROM qingka_wangke_pay WHERE out_trade_no=? AND biz_type=?", outNo, BIZ_TYPE_SHOP);
        if (shopCount > 0) {
          return Result.yes("SHOP_ORDER_SKIP");
        }
      }
      return Result.no("\u8ba2\u5355\u4e0d\u5b58\u5728");
    }
    Map<String, Object> o = rows.get(0);
    if (BIZ_TYPE_SHOP.equalsIgnoreCase(trim(txt(o.get("biz_type"))))) {
      return Result.yes("SHOP_ORDER_SKIP");
    }
    BigDecimal om = amt(toD(o.get("money")));
    BigDecimal cm = amt(toD(ms));
    if (om.compareTo(cm) != 0) return Result.no("\u91d1\u989d\u4e0d\u5339\u914d");

    String now = now();
    String tradeNo = txt(p.get("trade_no"));
    String type = normType(txt(p.get("type")));
    int payOid = toI(o.get("oid"), 0);
    int u = zxczMap.update(
      "UPDATE qingka_wangke_pay SET status='1',endtime=?,trade_no=?,type=COALESCE(NULLIF(?,''),type) WHERE oid=? AND status='0'",
      now,
      tradeNo,
      type,
      payOid
    );
    if (u > 0) {
      CreditResult credit = credit(toI(o.get("uid"), 0), om, payOid);
      zxczMap.update("UPDATE qingka_wangke_pay SET money2=? WHERE oid=? LIMIT 1", money(credit.creditedAmount), payOid);
      return Result.yes(credit.message);
    }
    zxczMap.update(
      "UPDATE qingka_wangke_pay SET endtime=?,trade_no=?,type=COALESCE(NULLIF(?,''),type) WHERE oid=? LIMIT 1",
      now,
      tradeNo,
      type,
      payOid
    );
    return Result.yes("\u652f\u4ed8\u6210\u529f\uff08\u8ba2\u5355\u5df2\u5904\u7406\uff09");
  }

  private CreditResult credit(Integer uid, BigDecimal m, Integer payOid) {
    if (uid == null || uid <= 0 || zxczMap.selectUserByUid(uid) == null) throw new BizException(400, "\u7528\u6237\u4e0d\u5b58\u5728");
    Map<String, Object> act = activity(uid);
    boolean on = confB("epay_zs_kg", false);
    boolean mijiaJoin = confB("epay_zs_mijia", false);
    boolean zhiyaJoin = confB("epay_zs_zhiya", false);
    boolean isMijia = isMijiaUser(uid);
    boolean isZhiya = isZhiyaUser(uid);
    List<String> blockedReasons = buildGiftBlockedReasons(isMijia, mijiaJoin, isZhiya, zhiyaJoin);
    boolean allow = blockedReasons.isEmpty();

    BigDecimal bonus = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    boolean actHit = false;
    if (
      allow &&
      bool(act.get("enabled")) &&
      bool(act.get("isToday")) &&
      m.compareTo(amt(toD(act.get("maxAmount")))) <= 0 &&
      countTodayActivityGiftOrders(uid) <= 0
    ) {
      actHit = true;
      String giftMode = trim(txt(act.get("giftMode")));
      int min = toI(act.get("minPercent"), 20);
      int max = toI(act.get("maxPercent"), 40);
      int fixed = toI(act.get("fixedPercent"), min);
      int percent;
      if ("fixed".equalsIgnoreCase(giftMode)) {
        percent = Math.max(0, fixed);
      } else {
        int minPercent = Math.max(0, min);
        int maxPercent = Math.max(minPercent, max);
        percent = ThreadLocalRandom.current().nextInt(minPercent, maxPercent + 1);
      }
      bonus = m.multiply(BigDecimal.valueOf(percent)).divide(new BigDecimal("100"), 2, RoundingMode.DOWN);
      BigDecimal bonusCap = amt(toD(act.get("bonusCap")));
      if (bonusCap.compareTo(BigDecimal.ZERO) > 0 && bonus.compareTo(bonusCap) > 0) {
        bonus = bonusCap;
      }
    } else if (allow && on) {
      bonus = normalBonus(m, conf("epay_zs", "[]"));
    }

    BigDecimal c = m.add(bonus).setScale(2, RoundingMode.HALF_UP);
    zxczMap.update("UPDATE qingka_wangke_user SET money=CAST(IFNULL(money,0) AS DECIMAL(16,3)) + ?, zcz=CAST(IFNULL(zcz,0) AS DECIMAL(16,3)) + ? WHERE uid=? LIMIT 1", c, m, uid);
    if (hasPayActivityHitColumn() && payOid != null && payOid > 0) {
      zxczMap.update("UPDATE qingka_wangke_pay SET activity_hit=? WHERE oid=? LIMIT 1", actHit ? 1 : 0, payOid);
    }
    String noGiftReason = resolveNoGiftReason(m, bonus, allow, blockedReasons, on, act, actHit);
    String msg = "\u5728\u7ebf\u5145\u503c " + money(m) + "\uff0c\u8d60\u9001 " + money(bonus) + "\uff0c\u5171\u5230\u8d26 " + money(c) + (noGiftReason.isEmpty() ? "" : "\uff0c\u672a\u8d60\u9001\u539f\u56e0\uff1a" + noGiftReason);
    writeLog(uid, LOG_ONLINE, msg, c);
    if (actHit && bonus.compareTo(BigDecimal.ZERO) > 0) {
      String activityName = trim(txt(act.get("name")));
      String activityText = activityName == null
        ? ("\u5145\u503c " + money(m) + "\uff0c\u6d3b\u52a8\u8d60\u9001 " + money(bonus))
        : ("\u3010" + activityName + "\u3011\u5145\u503c " + money(m) + "\uff0c\u6d3b\u52a8\u8d60\u9001 " + money(bonus));
      writeLog(uid, LOG_ACTIVITY_GIFT, activityText, bonus);
    }
    return new CreditResult(m, bonus, c, msg);
  }

  private BigDecimal normalBonus(BigDecimal m, String json) {
    try {
      List<Map<String, Object>> list = om.readValue(trim(json) == null ? "[]" : json, new TypeReference<List<Map<String, Object>>>() {});
      for (Map<String, Object> r : list) {
        BigDecimal min = amt(toD(r.get("min")));
        BigDecimal max = amt(toD(r.get("max")));
        BigDecimal p = amt(toD(r.get("zsprice")));
        boolean hit = m.compareTo(min) >= 0 && (max.compareTo(BigDecimal.ZERO) <= 0 || m.compareTo(max) <= 0);
        if (hit) return m.multiply(p).divide(new BigDecimal("100"), 2, RoundingMode.DOWN);
      }
    } catch (Exception ignored) {}
    return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
  }

  private Map<String, Object> activity(Integer uid) {
    boolean en = confB("epay_zs_hdkg", false);
    int d = day(toI(conf("epay_zs_hdtime", "4"), 4));
    int nowD = LocalDate.now(ZONE).getDayOfWeek().getValue();
    BigDecimal maxM = amt(toD(conf("epay_zs_hdmoney", "50")));
    int[] rg = rg(conf("epay_zs_hdzs", "20%-40%"));
    String giftMode = normalizeGiftMode(conf("epay_zs_hd_mode", "random"));
    int fixedPercent = Math.max(0, toI(conf("epay_zs_hd_fixed_percent", String.valueOf(rg[0])), rg[0]));
    BigDecimal bonusCap = amt(toD(conf("epay_zs_hd_bonus_cap", "0")));
    String name = "\u75af\u72c2\u661f\u671f" + cn(d);
    int c = countTodayActivityGiftOrders(uid);
    boolean normalGiftEnabled = confB("epay_zs_kg", false);
    boolean mijiaJoin = confB("epay_zs_mijia", false);
    boolean zhiyaJoin = confB("epay_zs_zhiya", false);
    boolean isMijiaUser = isMijiaUser(uid);
    boolean isZhiyaUser = isZhiyaUser(uid);
    List<String> blockedReasons = buildGiftBlockedReasons(isMijiaUser, mijiaJoin, isZhiyaUser, zhiyaJoin);
    List<Map<String, Object>> normalRules = parseNormalRules(conf("epay_zs", "[]"));

    Map<String, Object> a = new LinkedHashMap<>();
    a.put("enabled", en);
    a.put("name", name);
    a.put("dayOfWeek", d);
    a.put("dayLabel", week(d));
    a.put("isToday", nowD == d);
    a.put("open", en && nowD == d);
    a.put("count", c);
    a.put("participated", c > 0);
    a.put("maxAmount", maxM.doubleValue());
    a.put("giftRange", rg[0] + "%-" + rg[1] + "%");
    a.put("minPercent", rg[0]);
    a.put("maxPercent", rg[1]);
    a.put("giftMode", giftMode);
    a.put("fixedPercent", fixedPercent);
    a.put("bonusCap", bonusCap.doubleValue());
    a.put("normalGiftEnabled", normalGiftEnabled);
    a.put("mijiaJoin", mijiaJoin);
    a.put("zhiyaJoin", zhiyaJoin);
    a.put("isMijiaUser", isMijiaUser);
    a.put("isZhiyaUser", isZhiyaUser);
    a.put("giftEligible", blockedReasons.isEmpty());
    a.put("giftBlockedReasons", blockedReasons);
    a.put("giftBlockedReason", blockedReasons.isEmpty() ? "" : String.join("\uff1b", blockedReasons));
    a.put("normalRules", normalRules);

    List<String> rules = new ArrayList<>();
    if ("fixed".equals(giftMode)) {
      rules.add("\u6d3b\u52a8\u8d60\u9001\uff1a" + week(d) + "\u9996\u5355\u4e0d\u8d85\u8fc7 " + money(maxM) + "\uff0c\u56fa\u5b9a\u8d60\u9001 " + fixedPercent + "%");
    } else {
      rules.add("\u6d3b\u52a8\u8d60\u9001\uff1a" + week(d) + "\u9996\u5355\u4e0d\u8d85\u8fc7 " + money(maxM) + "\uff0c\u533a\u95f4\u968f\u673a\u8d60\u9001 " + rg[0] + "%-" + rg[1] + "%");
    }
    if (bonusCap.compareTo(BigDecimal.ZERO) > 0) {
      rules.add("\u6d3b\u52a8\u8d60\u9001\u5c01\u9876\uff1a\u5355\u7b14\u6700\u9ad8\u8d60\u9001 " + money(bonusCap));
    }
    rules.add("\u6d3b\u52a8\u9650\u5236\uff1a\u6bcf\u4eba\u6bcf\u4e2a\u6d3b\u52a8\u65e5\u4ec5\u4e00\u6b21");
    rules.add("\u666e\u901a\u8d60\u9001\uff1a" + (normalGiftEnabled ? "\u5df2\u5f00\u542f" : "\u672a\u5f00\u542f"));
    rules.add("\u5bc6\u4ef7\u7528\u6237\u53c2\u4e0e\uff1a" + (mijiaJoin ? "\u652f\u6301" : "\u4e0d\u652f\u6301"));
    rules.add("\u8d28\u62bc\u7528\u6237\u53c2\u4e0e\uff1a" + (zhiyaJoin ? "\u652f\u6301" : "\u4e0d\u652f\u6301"));
    for (Map<String, Object> rule : normalRules) {
      BigDecimal min = amt(toD(rule.get("min")));
      BigDecimal max = amt(toD(rule.get("max")));
      int percent = toI(rule.get("percent"), 0);
      if (max.compareTo(BigDecimal.ZERO) > 0) {
        rules.add("\u666e\u901a\u89c4\u5219\uff1a\u5145\u503c " + money(min) + "-" + money(max) + "\uff0c\u8d60\u9001 " + percent + "%");
      } else {
        rules.add("\u666e\u901a\u89c4\u5219\uff1a\u5145\u503c\u6ee1 " + money(min) + "\uff0c\u8d60\u9001 " + percent + "%");
      }
    }
    if (normalRules.isEmpty()) {
      rules.add("\u666e\u901a\u89c4\u5219\uff1a\u6682\u672a\u914d\u7f6e");
    }
    if (!blockedReasons.isEmpty()) {
      rules.add("\u5f53\u524d\u8d26\u53f7\u8d60\u9001\u53d7\u9650\uff1a" + String.join("\uff1b", blockedReasons));
    }
    a.put("ruleTexts", rules);
    return a;
  }

  private String resolveNoGiftReason(
    BigDecimal amount,
    BigDecimal bonus,
    boolean allowGift,
    List<String> blockedReasons,
    boolean normalGiftEnabled,
    Map<String, Object> activity,
    boolean activityHit
  ) {
    if (bonus.compareTo(BigDecimal.ZERO) > 0) {
      return "";
    }
    if (!allowGift && !blockedReasons.isEmpty()) {
      return String.join("\uff1b", blockedReasons);
    }
    if (!activityHit && bool(activity.get("enabled")) && bool(activity.get("isToday")) && bool(activity.get("participated"))) {
      return "\u4eca\u65e5\u6d3b\u52a8\u8d60\u9001\u5df2\u53c2\u4e0e";
    }
    if (!activityHit && bool(activity.get("enabled")) && bool(activity.get("isToday")) && amount.compareTo(amt(toD(activity.get("maxAmount")))) > 0) {
      return "\u672c\u6b21\u5145\u503c\u8d85\u8fc7\u6d3b\u52a8\u8d60\u9001\u4e0a\u9650";
    }
    if (!normalGiftEnabled) {
      return "\u666e\u901a\u8d60\u9001\u672a\u5f00\u542f";
    }
    return "\u672a\u547d\u4e2d\u666e\u901a\u8d60\u9001\u89c4\u5219";
  }

  private List<String> buildGiftBlockedReasons(boolean isMijia, boolean mijiaJoin, boolean isZhiya, boolean zhiyaJoin) {
    List<String> reasons = new ArrayList<>();
    if (isMijia && !mijiaJoin) {
      reasons.add("\u672c\u6b21\u5145\u503c\u56e0\u60a8\u662f\u5bc6\u4ef7\u7528\u6237\u4e0d\u53c2\u4e0e\u8d60\u9001");
    }
    if (isZhiya && !zhiyaJoin) {
      reasons.add("\u672c\u6b21\u5145\u503c\u56e0\u60a8\u662f\u8d28\u62bc\u7528\u6237\u4e0d\u53c2\u4e0e\u8d60\u9001");
    }
    return reasons;
  }

  private boolean isMijiaUser(Integer uid) {
    return count("SELECT COUNT(*) FROM qingka_wangke_mijia WHERE uid=? LIMIT 1", uid) > 0;
  }

  private boolean isZhiyaUser(Integer uid) {
    try {
      return count(
        "SELECT COUNT(*) FROM qingka_wangke_zhiya_records a LEFT JOIN qingka_wangke_zhiya_config b ON b.id=a.config_id WHERE a.uid=? AND a.status=1 AND b.status=1 AND a.endtime > NOW()",
        uid
      ) > 0;
    } catch (Exception ex) {
      return false;
    }
  }

  private List<Map<String, Object>> parseNormalRules(String json) {
    List<Map<String, Object>> rules = new ArrayList<>();
    try {
      String source = trim(json);
      if (source == null) {
        return rules;
      }
      List<Map<String, Object>> rawList = om.readValue(source, new TypeReference<List<Map<String, Object>>>() {});
      for (Map<String, Object> item : rawList) {
        BigDecimal min = amt(toD(item.get("min")));
        BigDecimal max = amt(toD(item.get("max")));
        int percent = toI(item.get("percent"), Integer.MIN_VALUE);
        if (percent == Integer.MIN_VALUE) {
          percent = toI(item.get("zsprice"), 0);
        }
        if (percent < 0) {
          percent = 0;
        }

        Map<String, Object> normalized = new LinkedHashMap<>();
        normalized.put("min", min.doubleValue());
        normalized.put("max", max.doubleValue());
        normalized.put("percent", percent);
        normalized.put("label", max.compareTo(BigDecimal.ZERO) > 0
          ? ("Recharge " + money(min) + "-" + money(max) + ", bonus " + percent + "%")
          : ("Recharge >= " + money(min) + ", bonus " + percent + "%"));
        rules.add(normalized);
      }
    } catch (Exception ignored) {}
    return rules;
  }
  private ZxczSubmitContext prepareSubmitContext(Integer uid, String outTradeNo, String type, String baseUrl, String host) {
    Map<String, Object> user = requireUser(uid);
    assertOnlineRechargeAllowed(user);
    String payType = normType(type);
    String no = trim(outTradeNo);
    if (no == null) throw new BizException(400, "Order number is required");
    if (!payEnabled(payType)) throw new BizException(400, "Pay type is disabled");

    List<Map<String, Object>> rows = zxczMap.queryForList(
      "SELECT oid,out_trade_no,name,money,status FROM qingka_wangke_pay WHERE out_trade_no=? AND uid=?" + nonShopPayClause("") + " ORDER BY oid DESC LIMIT 1",
      no,
      uid
    );
    if (rows.isEmpty()) throw new BizException(404, "Order not found");
    Map<String, Object> order = rows.get(0);
    if (toI(order.get("status"), 0) == 1) throw new BizException(400, "Order already paid");
    int payOid = toI(order.get("oid"), 0);
    zxczMap.update("UPDATE qingka_wangke_pay SET type=? WHERE oid=? LIMIT 1", payType, payOid);

    String api = trim(conf("epay_api", ""));
    String pid = trim(conf("epay_pid", ""));
    String key = trim(conf("epay_key", ""));
    if (api == null || pid == null || key == null) throw new BizException(400, "Payment config is incomplete");

    String apiRoot = apiBase(api);
    String origin = apiOrigin(apiRoot);
    Map<String, String> p = new TreeMap<>();
    p.put("pid", pid);
    p.put("type", payType);
    p.put("notify_url", baseUrl + "/api/grzx/zxcz/notify_url.php");
    p.put("return_url", baseUrl + "/api/grzx/zxcz/return_url.php");
    p.put("out_trade_no", txt(order.get("out_trade_no")));
    p.put("name", txt(order.get("name")));
    p.put("money", money(toD(order.get("money"))));
    p.put("sitename", trim(host) == null ? "qingka" : trim(host));
    p.put("sign", md5Sign(p, key));
    p.put("sign_type", "MD5");

    return new ZxczSubmitContext(
      payOid,
      no,
      payType,
      money(toD(order.get("money"))),
      apiRoot + "submit.php?_input_charset=utf-8",
      origin,
      urlOrigin(baseUrl),
      p
    );
  }

  private String submitAndGetRedirect(String submitUrl, Map<String, String> formData, String requestOrigin) {
    try {
      HttpClient client = HttpClient.newBuilder().connectTimeout(HTTP_CONNECT_TIMEOUT).followRedirects(HttpClient.Redirect.NEVER).build();
      HttpRequest.Builder reqBuilder = HttpRequest.newBuilder(URI.create(submitUrl))
        .timeout(HTTP_READ_TIMEOUT)
        .header("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
        .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8");
      String origin = trim(requestOrigin);
      if (origin != null) {
        reqBuilder.header("Origin", origin);
        reqBuilder.header("Referer", origin + "/");
      }
      HttpRequest req = reqBuilder.POST(HttpRequest.BodyPublishers.ofString(q(formData), StandardCharsets.UTF_8)).build();
      HttpResponse<String> resp = client.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
      String location = resp.headers().firstValue("location").orElse(null);
      if (location == null) {
        location = parsePayLocationFromHtml(resp.body());
      }
      if (location == null) {
        String snippet = txt(resp.body()).replace("\r", " ").replace("\n", " ").trim();
        if (snippet.length() > 120) snippet = snippet.substring(0, 120);
        throw new BizException(502, "\u652f\u4ed8\u5e73\u53f0\u672a\u8fd4\u56de\u8df3\u8f6c\u5730\u5740: " + snippet);
      }
      return location;
    } catch (BizException ex) {
      throw ex;
    } catch (Exception ex) {
      throw new BizException(502, "\u83b7\u53d6\u4e8c\u7ef4\u7801\u5931\u8d25\uff1a" + ex.getMessage());
    }
  }

  private String parsePayLocationFromHtml(String html) {
    String body = txt(html);
    Matcher pathMatcher = PAY_PATH_PATTERN.matcher(body);
    if (pathMatcher.find()) {
      return pathMatcher.group(1);
    }
    Matcher jsonMatcher = ORDER_JSON_PATTERN.matcher(body);
    if (jsonMatcher.find()) {
      return "/pay/" + jsonMatcher.group(1);
    }
    Matcher orderMatcher = ORDER_ID_PATTERN.matcher(body);
    if (orderMatcher.find()) {
      return "/pay/" + orderMatcher.group(1);
    }
    return null;
  }

  private Map<String, Object> postGatewayJson(String url, Map<String, Object> payload) {
    try {
      HttpClient client = HttpClient.newBuilder().connectTimeout(HTTP_CONNECT_TIMEOUT).build();
      String json = om.writeValueAsString(payload);
      HttpRequest req = HttpRequest.newBuilder(URI.create(url))
        .timeout(HTTP_READ_TIMEOUT)
        .header("Content-Type", "application/json")
        .header("Accept", "application/json")
        .POST(HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8))
        .build();
      HttpResponse<String> resp = client.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
      if (resp.statusCode() >= 400) {
        throw new BizException(502, "\u652f\u4ed8\u5e73\u530d\u5e94\u5f02\u5e38");
      }
      Map<String, Object> body = om.readValue(resp.body(), new TypeReference<Map<String, Object>>() {});
      int code = toI(body.get("code"), -1);
      if (code != 200 && code != 0) {
        throw new BizException(502, txt(body.get("message")));
      }
      return body;
    } catch (BizException ex) {
      throw ex;
    } catch (Exception ex) {
      throw new BizException(502, "\u8bf7\u6c42\u652f\u4ed8\u5e73\u53f0\u5931\u8d25\uff1a" + ex.getMessage());
    }
  }

  private String parseGatewayOrderId(String location) {
    String raw = trim(location);
    if (raw == null) return null;
    String path = raw;
    try {
      if (raw.startsWith("http://") || raw.startsWith("https://")) {
        path = URI.create(raw).getPath();
      } else if (!raw.startsWith("/")) {
        path = "/" + raw;
      }
    } catch (Exception ignored) {}
    int idx = path.lastIndexOf('/');
    if (idx < 0 || idx >= path.length() - 1) return null;
    String id = path.substring(idx + 1);
    int qIdx = id.indexOf('?');
    if (qIdx >= 0) id = id.substring(0, qIdx);
    id = id.trim();
    return id.isEmpty() ? null : id;
  }

  private String toAbsoluteUrl(String origin, String location) {
    String raw = trim(location);
    if (raw == null) return "";
    if (raw.startsWith("http://") || raw.startsWith("https://")) return raw;
    if (raw.startsWith("/")) return origin + raw;
    return origin + "/" + raw;
  }

  private OrderQueryContext buildOrderQueryContext(
    Integer uid,
    boolean admin,
    Integer status,
    String keyword,
    String uidKeyword,
    String startAt,
    String endAt
  ) {
    String kw = trim(keyword);
    String uidKw = admin ? trim(uidKeyword) : null;
    String start = normalizeDateTime(startAt, false);
    String end = normalizeDateTime(endAt, true);

    StringBuilder from = new StringBuilder(
      " FROM qingka_wangke_pay p LEFT JOIN qingka_wangke_user u ON u.uid=p.uid WHERE 1=1"
    );
    from.append(nonShopPayClause("p."));
    List<Object> args = new ArrayList<>();

    if (admin) {
      if (uidKw != null) {
        from.append(" AND CAST(p.uid AS CHAR) LIKE ?");
        args.add("%" + uidKw + "%");
      }
    } else {
      from.append(" AND p.uid=?");
      args.add(uid);
    }

    if (status != null && status >= 0) {
      from.append(" AND p.status=?");
      args.add(status);
    }

    if (start != null) {
      from.append(" AND p.addtime>=?");
      args.add(start);
    }
    if (end != null) {
      from.append(" AND p.addtime<=?");
      args.add(end);
    }

    if (kw != null) {
      from.append(" AND (p.out_trade_no LIKE ? OR p.name LIKE ? OR COALESCE(u.user,'') LIKE ?");
      args.add("%" + kw + "%");
      args.add("%" + kw + "%");
      args.add("%" + kw + "%");
      if (admin) {
        from.append(" OR CAST(p.uid AS CHAR) LIKE ?");
        args.add("%" + kw + "%");
      }
      from.append(")");
    }
    return new OrderQueryContext(from.toString(), args);
  }

  private String normalizeDateTime(String raw, boolean endOfDay) {
    String text = trim(raw);
    if (text == null) {
      return null;
    }
    try {
      if (text.length() == 10) {
        LocalDate date = LocalDate.parse(text);
        LocalDateTime dt = endOfDay ? date.atTime(23, 59, 59) : date.atStartOfDay();
        return dt.format(TS);
      }
      LocalDateTime dt = LocalDateTime.parse(text, TS);
      return dt.format(TS);
    } catch (Exception ignore) {
      return null;
    }
  }

  private String activityHitSelectExpr(String aliasPrefix) {
    String prefix = aliasPrefix == null ? "" : aliasPrefix.trim();
    if (!hasPayActivityHitColumn()) {
      return ",0 AS activity_hit";
    }
    return ",COALESCE(" + prefix + "activity_hit,0) AS activity_hit";
  }

  private String repairAuditSelectExpr(String aliasPrefix) {
    String prefix = aliasPrefix == null ? "" : aliasPrefix.trim();
    if (!hasPayRepairAuditColumns()) {
      return ",0 AS repair_uid,'' AS repair_reason,'' AS repair_time";
    }
    return ",COALESCE(" + prefix + "repair_uid,0) AS repair_uid,COALESCE(" + prefix + "repair_reason,'') AS repair_reason,COALESCE(" + prefix + "repair_time,'') AS repair_time";
  }

  private String buildOrderCsv(List<Map<String, Object>> rows, boolean admin) {
    StringBuilder sb = new StringBuilder();
    sb.append('\uFEFF');
    if (admin) {
      sb.append("UID,账号,订单号,支付方式,充值积分,到账积分,状态,活动赠送命中,补单操作人UID,补单原因,补单时间,创建时间,完成时间\n");
    } else {
      sb.append("订单号,支付方式,充值积分,到账积分,状态,活动赠送命中,创建时间,完成时间\n");
    }

    for (Map<String, Object> row : rows) {
      if (admin) {
        sb
          .append(csv(txt(row.get("uid")))).append(',')
          .append(csv(txt(row.get("user_name")))).append(',')
          .append(csv(txt(row.get("out_trade_no")))).append(',')
          .append(csv(txt(row.get("type")))).append(',')
          .append(csv(txt(row.get("money")))).append(',')
          .append(csv(txt(row.get("money2")))).append(',')
          .append(csv(txt(row.get("status_text")))).append(',')
          .append(csv(toI(row.get("activity_hit"), 0) == 1 ? "\u662f" : "\u5426")).append(',')
          .append(csv(txt(row.get("repair_uid")))).append(',')
          .append(csv(txt(row.get("repair_reason")))).append(',')
          .append(csv(txt(row.get("repair_time")))).append(',')
          .append(csv(txt(row.get("addtime")))).append(',')
          .append(csv(txt(row.get("endtime"))))
          .append('\n');
      } else {
        sb
          .append(csv(txt(row.get("out_trade_no")))).append(',')
          .append(csv(txt(row.get("type")))).append(',')
          .append(csv(txt(row.get("money")))).append(',')
          .append(csv(txt(row.get("money2")))).append(',')
          .append(csv(txt(row.get("status_text")))).append(',')
          .append(csv(toI(row.get("activity_hit"), 0) == 1 ? "\u662f" : "\u5426")).append(',')
          .append(csv(txt(row.get("addtime")))).append(',')
          .append(csv(txt(row.get("endtime"))))
          .append('\n');
      }
    }
    return sb.toString();
  }

  private String csv(String value) {
    String text = value == null ? "" : value;
    return "\"" + text.replace("\"", "\"\"") + "\"";
  }

  private Map<String, Object> loadPayRow(Integer uid, String outTradeNo) {
    List<Map<String, Object>> rows = zxczMap.queryForList(
      "SELECT oid,out_trade_no,uid,status,money,money2,type,trade_no,addtime,endtime"
        + bizTypeSelectExpr("")
        + activityHitSelectExpr("")
        + repairAuditSelectExpr("")
        + " FROM qingka_wangke_pay WHERE out_trade_no=? AND uid=?"
        + nonShopPayClause("")
        + " ORDER BY oid DESC LIMIT 1",
      outTradeNo,
      uid
    );
    return rows.isEmpty() ? null : rows.get(0);
  }

  private Map<String, Object> loadPayRowAny(String outTradeNo) {
    List<Map<String, Object>> rows = zxczMap.queryForList(
      "SELECT oid,out_trade_no,uid,status,money,money2,type,trade_no,addtime,endtime"
        + bizTypeSelectExpr("")
        + activityHitSelectExpr("")
        + repairAuditSelectExpr("")
        + " FROM qingka_wangke_pay WHERE out_trade_no=?"
        + nonShopPayClause("")
        + " ORDER BY oid DESC LIMIT 1",
      outTradeNo
    );
    return rows.isEmpty() ? null : rows.get(0);
  }

  private String gatewayTradeNo(String gatewayOrderId) {
    String id = trim(gatewayOrderId);
    return id == null ? "" : "GW:" + id;
  }

  private List<Map<String, Object>> buildOrderList(List<Map<String, Object>> rows, boolean admin) {
    List<Map<String, Object>> orders = new ArrayList<>();
    for (Map<String, Object> row : rows) {
      orders.add(buildOrderRow(row, admin));
    }
    return orders;
  }

  private Map<String, Object> buildOrderRow(Map<String, Object> row, boolean admin) {
    int status = toI(row.get("status"), 0);
    Map<String, Object> out = new LinkedHashMap<>();
    out.put("oid", toI(row.get("oid"), 0));
    out.put("out_trade_no", txt(row.get("out_trade_no")));
    out.put("type", payLabel(txt(row.get("type"))));
    out.put("uid", toI(row.get("uid"), 0));
    out.put("user_name", txt(row.get("user_name")));
    out.put("name", txt(row.get("name")));
    out.put("money", money(toD(row.get("money"))));
    out.put("money2", money(toD(row.get("money2"))));
    out.put("addtime", txt(row.get("addtime")));
    out.put("endtime", txt(row.get("endtime")));
    out.put("status", status);
    out.put("status_text", statusLabel(status));
    out.put("activity_hit", toI(row.get("activity_hit"), 0));
    out.put("repair_uid", toI(row.get("repair_uid"), 0));
    out.put("repair_reason", txt(row.get("repair_reason")));
    out.put("repair_time", txt(row.get("repair_time")));
    out.put("can_repair", admin && status != 1);
    return out;
  }

  private String parseGatewayTradeNo(String tradeNo) {
    String t = trim(tradeNo);
    if (t == null) return null;
    if (t.startsWith("GW:")) return trim(t.substring(3));
    if (t.matches("^[A-Za-z0-9]{12,}$")) return t;
    return null;
  }

  private boolean isGatewayPaid(int gatewayStatus, Map<String, Object> data) {
    if (gatewayStatus == 2 || gatewayStatus == 4) return true;
    String tradeStatus = trim(txt(data.get("trade_status")));
    if ("TRADE_SUCCESS".equalsIgnoreCase(tradeStatus) || "TRADE_FINISHED".equalsIgnoreCase(tradeStatus)) return true;
    return bool(data.get("paid")) || bool(data.get("is_paid")) || bool(data.get("pay_success"));
  }

  private boolean isGatewayExpired(int gatewayStatus, Map<String, Object> data) {
    if (gatewayStatus == 3 || gatewayStatus == -1) return true;
    String text = trim(txt(data.get("status_text")));
    return "expired".equalsIgnoreCase(text) || "timeout".equalsIgnoreCase(text);
  }

  private void expireKami() {
    zxczMap.update("UPDATE qingka_wangke_kami SET status='2', uptime=? WHERE status='1' AND endtime IS NOT NULL AND TRIM(endtime)<>'' AND STR_TO_DATE(SUBSTRING_INDEX(endtime,'--',1),'%Y-%m-%d %H:%i:%s') IS NOT NULL AND STR_TO_DATE(SUBSTRING_INDEX(endtime,'--',1),'%Y-%m-%d %H:%i:%s') < NOW()", now());
  }

  private void kamiLimit(Integer uid, Map<String, Object> k) {
    int only = toI(k.get("onlynum"), 0);
    if (only <= 0) return;
    String add = trim(txt(k.get("addtime")));
    if (add == null) return;
    int used = count("SELECT COUNT(*) FROM qingka_wangke_kami WHERE user_uid=? AND addtime=?", uid, add);
    if (used >= only) throw new BizException(400, "\u5f53\u524d\u6279\u6b21\u5361\u5bc6\u5df2\u4e0d\u80fd\u9886\u53d6");
  }

  private boolean payEnabled(String t) { return switch (t) { case "alipay" -> confB("is_alipay", true); case "wxpay" -> confB("is_wxpay", true); case "usdt", "qqpay" -> confB("is_qqpay", false); default -> false; }; }
  private String normType(String t) { String v = trim(t); if (v == null) return ""; String l = v.toLowerCase(); if ("alipay".equals(l) || "\u652f\u4ed8\u5b9d".equals(v)) return "alipay"; if ("wxpay".equals(l) || "\u5fae\u4fe1".equals(v) || "\u5fae\u4fe1\u652f\u4ed8".equals(v)) return "wxpay"; if ("qqpay".equals(l) || "qq".equalsIgnoreCase(v) || "usdt".equals(l) || "usdt-trc20".equalsIgnoreCase(v)) return "usdt"; if ("\u5361\u5bc6".equals(v) || "kami".equals(l)) return "kami"; return l; }
  private String payLabel(String r) { return switch (normType(r)) { case "alipay" -> "\u652f\u4ed8\u5b9d"; case "wxpay" -> "\u5fae\u4fe1\u652f\u4ed8"; case "usdt", "qqpay" -> "\u6cf0\u8fbe\u5e01\uff08\u6ce2\u573a\u901a\u9053\uff09"; case "kami" -> "\u5361\u5bc6"; default -> trim(r) == null ? "\u672a\u77e5" : r; }; }
  private String statusLabel(int status) { return switch (status) { case 1 -> "\u5df2\u652f\u4ed8"; case 2 -> "\u5df2\u53d6\u6d88"; case 3 -> "\u5df2\u8fc7\u671f"; default -> "\u5f85\u652f\u4ed8"; }; }

  private boolean verify(Map<String, String> src, String sign, String key) {
    Map<String, String> f = new TreeMap<>();
    for (Map.Entry<String, String> e : src.entrySet()) { if ("sign".equals(e.getKey()) || "sign_type".equals(e.getKey()) || trim(e.getValue()) == null) continue; f.put(e.getKey(), e.getValue()); }
    return md5Sign(f, key).equalsIgnoreCase(sign);
  }

  private String md5Sign(Map<String, String> p, String key) { StringBuilder sb = new StringBuilder(); for (Map.Entry<String, String> e : p.entrySet()) { String v = trim(e.getValue()); if (v == null) continue; if (sb.length() > 0) sb.append('&'); sb.append(e.getKey()).append('=').append(v); } return DigestUtils.md5DigestAsHex((sb + key).getBytes(StandardCharsets.UTF_8)); }
  private String q(Map<String, String> p) { StringBuilder sb = new StringBuilder(); for (Map.Entry<String, String> e : p.entrySet()) { String v = trim(e.getValue()); if (v == null) continue; if (sb.length() > 0) sb.append('&'); sb.append(e.getKey()).append('=').append(URLEncoder.encode(v, StandardCharsets.UTF_8)); } return sb.toString(); }
  private String apiBase(String a) { String o = a.trim(); if (!(o.startsWith("http://") || o.startsWith("https://"))) o = "http://" + o; if (!o.endsWith("/")) o += "/"; return o; }
  private String apiOrigin(String apiBaseUrl) {
    URI uri = URI.create(apiBaseUrl);
    String scheme = uri.getScheme() == null ? "http" : uri.getScheme();
    int port = uri.getPort();
    if (port > 0) return scheme + "://" + uri.getHost() + ":" + port;
    return scheme + "://" + uri.getHost();
  }
  private String urlOrigin(String rawUrl) {
    String v = trim(rawUrl);
    if (v == null) return null;
    try {
      URI uri = URI.create(v);
      if (uri.getScheme() == null || uri.getHost() == null) return null;
      int port = uri.getPort();
      if (port > 0) return uri.getScheme() + "://" + uri.getHost() + ":" + port;
      return uri.getScheme() + "://" + uri.getHost();
    } catch (Exception ignored) {
      return null;
    }
  }
  @SuppressWarnings("unchecked")
  private Map<String, Object> mapObj(Object v) {
    return v instanceof Map<?, ?> m ? (Map<String, Object>) m : new LinkedHashMap<>();
  }

  private Map<String, Object> requireUser(Integer uid) {
    if (uid == null || uid <= 0) throw new BizException(401, "Login required");
    Map<String, Object> user = zxczMap.selectUserByUid(uid);
    if (user == null) throw new BizException(404, "User not found");
    return user;
  }

  private boolean hasSuperRole(Integer uid) {
    if (uid == null || uid <= 0) {
      return false;
    }
    try {
      Long count =
        zxczMap.queryForObject(
          """
          SELECT COUNT(*)
          FROM qingka_wangke_user_role ur
          INNER JOIN qingka_wangke_role r ON r.id = ur.role_id
          WHERE ur.uid = ?
            AND r.status = 1
            AND r.enabled = 1
            AND UPPER(TRIM(IFNULL(r.role_key, ''))) IN ('R_SUPER', 'R_ADMIN', 'SUPER', 'ADMIN')
          """,
          Long.class,
          uid
        );
      return count != null && count > 0L;
    } catch (Exception ignore) {
      return false;
    }
  }

  private boolean hasOnlineRechargePermission(Map<String, Object> user) {
    int czAuth = toI(user.get("cz_auth"), 0);
    int parentUid = toI(user.get("uuid"), 0);
    return czAuth == 1 || hasSuperRole(parentUid);
  }

  private void assertOnlineRechargeAllowed(Map<String, Object> user) {
    if (!hasOnlineRechargePermission(user)) {
      throw new BizException(403, onlineRechargeDeniedReason(user));
    }
  }

  private String onlineRechargeDeniedReason(Map<String, Object> user) {
    int parentUid = toI(user.get("uuid"), 0);
    int czAuth = toI(user.get("cz_auth"), 0);
    if (czAuth == 1) {
      return "";
    }
    if (!hasSuperRole(parentUid)) {
      return "\u5f53\u524d\u8d26\u53f7\u4e0d\u652f\u6301\u5728\u7ebf\u5145\u503c\uff0c\u8bf7\u8054\u7cfb\u4e0a\u7ea7\u5904\u7406\u3002";
    }
    return "\u5f53\u524d\u8d26\u53f7\u4e0d\u652f\u6301\u5728\u7ebf\u5145\u503c\uff0c\u8bf7\u8054\u7cfb\u4e0a\u7ea7\u5904\u7406\u3002";
  }

  private Map<String, Object> buildParentInfo(Map<String, Object> user) {
    int parentUid = toI(user.get("uuid"), 0);
    Map<String, Object> parent = zxczMap.selectParentByUid(parentUid);

    Map<String, Object> info = new LinkedHashMap<>();
    info.put("uid", parentUid);
    if (parent == null) {
      info.put("qq", "\u672a\u8bbe\u7f6e");
      info.put("wx", "\u672a\u8bbe\u7f6e");
      info.put("moneyText", "\u672a\u8bbe\u7f6e");
      info.put("notice", "\u672a\u8bbe\u7f6e");
      return info;
    }

    String parentUser = txt(parent.get("user"));
    String parentQq = trim(txt(parent.get("qq")));
    info.put("qq", parentQq == null ? parentUser : parentQq);
    info.put("wx", trim(txt(parent.get("wx"))) == null ? "\u672a\u8bbe\u7f6e" : txt(parent.get("wx")));
    info.put("moneyText", parentBalanceText(toD(parent.get("money"))));
    String notice = trim(txt(parent.get("notice")));
    info.put("notice", notice == null ? "\u672a\u8bbe\u7f6e" : notice);
    return info;
  }

  private String parentBalanceText(BigDecimal money) {
    BigDecimal m = amt(money);
    if (m.compareTo(new BigDecimal("2000")) > 0) return "\u7ba1\u591f";
    if (m.compareTo(new BigDecimal("200")) > 0) return "\u5145\u8db3";
    if (m.compareTo(new BigDecimal("100")) > 0) return "\u591f\u7528\u5462";
    if (m.compareTo(new BigDecimal("10")) > 0) return "\u8fd8\u51d1\u5408";
    if (m.compareTo(BigDecimal.ZERO) > 0) return "\u4e0d\u591a\u4e86";
    return "\u672a\u8bbe\u7f6e";
  }

  private String conf(String k, String d) {
    String v = trim(zxczMap.findConfigValue(k));
    return v == null ? d : v;
  }

  private String nonShopPayClause(String aliasPrefix) {
    if (!hasPayBizTypeColumn()) {
      return "";
    }
    String prefix = aliasPrefix == null ? "" : aliasPrefix.trim();
    return " AND COALESCE(" + prefix + "biz_type,'') <> '" + BIZ_TYPE_SHOP + "'";
  }

  private String bizTypeSelectExpr(String aliasPrefix) {
    String prefix = aliasPrefix == null ? "" : aliasPrefix.trim();
    return hasPayBizTypeColumn() ? ("," + prefix + "biz_type") : ",'' AS biz_type";
  }

  private boolean hasPayBizTypeColumn() {
    if (hasPayBizTypeColumn != null) {
      return hasPayBizTypeColumn;
    }
    synchronized (this) {
      if (hasPayBizTypeColumn != null) {
        return hasPayBizTypeColumn;
      }
      try {
        Integer count = zxczMap.queryForObject(
          "SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'qingka_wangke_pay' AND COLUMN_NAME = 'biz_type'",
          Integer.class
        );
        hasPayBizTypeColumn = count != null && count > 0;
      } catch (Exception ex) {
        hasPayBizTypeColumn = false;
      }
      return hasPayBizTypeColumn;
    }
  }

  private boolean hasPayActivityHitColumn() {
    if (hasPayActivityHitColumn != null) {
      return hasPayActivityHitColumn;
    }
    synchronized (this) {
      if (hasPayActivityHitColumn != null) {
        return hasPayActivityHitColumn;
      }
      hasPayActivityHitColumn = hasPayColumn("activity_hit");
      return hasPayActivityHitColumn;
    }
  }

  private boolean hasPayRepairAuditColumns() {
    if (hasPayRepairAuditColumns != null) {
      return hasPayRepairAuditColumns;
    }
    synchronized (this) {
      if (hasPayRepairAuditColumns != null) {
        return hasPayRepairAuditColumns;
      }
      hasPayRepairAuditColumns = hasPayColumn("repair_uid") && hasPayColumn("repair_reason") && hasPayColumn("repair_time");
      return hasPayRepairAuditColumns;
    }
  }

  private boolean hasPayColumn(String columnName) {
    try {
      Integer count = zxczMap.queryForObject(
        "SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'qingka_wangke_pay' AND COLUMN_NAME = ?",
        Integer.class,
        columnName
      );
      return count != null && count > 0;
    } catch (Exception ex) {
      return false;
    }
  }

  private int countTodayActivityGiftOrders(Integer uid) {
    if (hasPayActivityHitColumn()) {
      return count(
        "SELECT COUNT(*) FROM qingka_wangke_pay WHERE uid=? AND status='1' AND activity_hit=1 AND DATE(IFNULL(endtime,addtime))=CURDATE()"
          + nonShopPayClause(""),
        uid
      );
    }
    return count("SELECT COUNT(*) FROM qingka_wangke_log WHERE uid=? AND type=? AND DATE(addtime)=CURDATE()", uid, LOG_ACTIVITY_GIFT);
  }

  private String normalizeGiftMode(String mode) {
    String text = trim(mode);
    if (text == null) {
      return "random";
    }
    String normalized = text.toLowerCase();
    if ("fixed".equals(normalized) || "random".equals(normalized)) {
      return normalized;
    }
    return "random";
  }

  private boolean confB(String k, boolean d) { String v = conf(k, d ? "1" : "0"); return "1".equals(v) || "true".equalsIgnoreCase(v) || "on".equalsIgnoreCase(v); }
  private int count(String sql, Object... args) { Integer v = zxczMap.queryForObject(sql, Integer.class, args); return v == null ? 0 : v; }

  private void writeLog(Integer uid, String type, String text, BigDecimal money) {
    try {
      wangkeLogSvc.recordAction(
        uid == null ? 0 : uid,
        sanitizeLogType(type),
        sanitizeLogText(text),
        formatMoney(money)
      );
    } catch (Exception ignored) {
    }
  }

  private String sanitizeLogType(String type) {
    String out = trim(type);
    if (out == null) {
      return "\u5728\u7ebf\u5145\u503c";
    }
    return out.length() <= 32 ? out : out.substring(0, 32);
  }

  private String sanitizeLogText(String text) {
    String out = text == null ? "" : text.replaceAll("\\s+", " ").trim();
    if (out.isEmpty()) {
      return "-";
    }
    return out.length() <= 200 ? out : out.substring(0, 200);
  }

  private String formatMoney(BigDecimal money) {
    BigDecimal value = amt(money);
    if (value.compareTo(BigDecimal.ZERO) == 0) {
      return "0";
    }
    String out = value.toPlainString();
    return value.compareTo(BigDecimal.ZERO) > 0 ? "+" + out : out;
  }

  private String now() { return LocalDateTime.now(ZONE).format(TS); }
  private String outNo() { return LocalDateTime.now(ZONE).format(NO) + ThreadLocalRandom.current().nextInt(10000000, 100000000); }
  private BigDecimal amt(BigDecimal v) { return (v == null ? BigDecimal.ZERO : v).setScale(2, RoundingMode.HALF_UP); }
  private String money(BigDecimal v) { return amt(v).toPlainString(); }
  private int toI(Object v, int d) { if (v == null) return d; if (v instanceof Number n) return n.intValue(); try { return Integer.parseInt(String.valueOf(v).trim()); } catch (Exception e) { return d; } }
  private long toL(Object v, long d) { if (v == null) return d; if (v instanceof Number n) return n.longValue(); try { return Long.parseLong(String.valueOf(v).trim()); } catch (Exception e) { return d; } }
  private BigDecimal toD(Object v) { if (v == null) return BigDecimal.ZERO; if (v instanceof BigDecimal b) return b; try { return new BigDecimal(String.valueOf(v).trim()); } catch (Exception e) { return BigDecimal.ZERO; } }
  private String txt(Object v) { return v == null ? "" : String.valueOf(v); }
  private String safe(String v) { return v == null ? "" : v.trim(); }
  private String trim(String v) { if (v == null) return null; String o = v.trim(); return o.isEmpty() ? null : o; }
  private boolean bool(Object v) { return (v instanceof Boolean b && b) || "1".equals(txt(v)) || "true".equalsIgnoreCase(txt(v)); }

  private int day(int d) { return (d < 1 || d > 7) ? 4 : d; }
  private int[] rg(String raw) { String t = raw == null ? "" : raw.replace("%", "").replace(" ", "").trim(); int min = 20, max = 40; if (!t.isEmpty()) { String[] a = t.split("-"); if (a.length == 1) { min = toI(a[0], 20); max = min; } else if (a.length >= 2) { min = toI(a[0], 20); max = toI(a[1], 40);} } if (min < 0) min = 0; if (max < min) max = min; return new int[]{min,max}; }
  private String week(int d) { return switch (d) { case 1 -> "\u5468\u4e00"; case 2 -> "\u5468\u4e8c"; case 3 -> "\u5468\u4e09"; case 4 -> "\u5468\u56db"; case 5 -> "\u5468\u4e94"; case 6 -> "\u5468\u516d"; case 7 -> "\u5468\u65e5"; default -> "\u5468\u56db"; }; }
  private String cn(int d) { return switch (d) { case 1 -> "\u4e00"; case 2 -> "\u4e8c"; case 3 -> "\u4e09"; case 4 -> "\u56db"; case 5 -> "\u4e94"; case 6 -> "\u516d"; case 7 -> "\u65e5"; default -> "\u56db"; }; }

  private String h(String s) { String r = s == null ? "" : s; return r.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;"); }
  private String js(String s) { String r = s == null ? "" : s; return r.replace("\\", "\\\\").replace("'", "\\'").replace("\"", "\\\"").replace("\r", "").replace("\n", ""); }

  private static final class OrderQueryContext {
    private final String fromSql;
    private final List<Object> args;

    private OrderQueryContext(String fromSql, List<Object> args) {
      this.fromSql = fromSql;
      this.args = args;
    }
  }

  private static final class ZxczSubmitContext {
    private final int payOid;
    private final String outTradeNo;
    private final String payType;
    private final BigDecimal amount;
    private final String submitUrl;
    private final String origin;
    private final String requestOrigin;
    private final Map<String, String> formData;

    private ZxczSubmitContext(
      int payOid,
      String outTradeNo,
      String payType,
      String amount,
      String submitUrl,
      String origin,
      String requestOrigin,
      Map<String, String> formData
    ) {
      this.payOid = payOid;
      this.outTradeNo = outTradeNo;
      this.payType = payType;
      this.amount = new BigDecimal(amount);
      this.submitUrl = submitUrl;
      this.origin = origin;
      this.requestOrigin = requestOrigin;
      this.formData = formData;
    }
  }

  private static final class CreditResult {
    private final BigDecimal amount;
    private final BigDecimal bonusAmount;
    private final BigDecimal creditedAmount;
    private final String message;

    private CreditResult(BigDecimal amount, BigDecimal bonusAmount, BigDecimal creditedAmount, String message) {
      this.amount = amount;
      this.bonusAmount = bonusAmount;
      this.creditedAmount = creditedAmount;
      this.message = message;
    }
  }

  private static final class Result {
    private final boolean ok;
    private final String msg;
    private Result(boolean ok, String msg) { this.ok = ok; this.msg = msg; }
    private static Result yes(String m) { return new Result(true, m == null ? "OK" : m); }
    private static Result no(String m) { return new Result(false, m == null ? "FAILED" : m); }
  }
}
