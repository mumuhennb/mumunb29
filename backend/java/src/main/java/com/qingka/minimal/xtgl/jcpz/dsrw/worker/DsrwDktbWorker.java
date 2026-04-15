package com.qingka.minimal.xtgl.jcpz.dsrw.worker;

import com.qingka.minimal.sxdk.baitan.support.BaitanGateway;
import com.qingka.minimal.sxdk.baitan.support.BaitanGateway.GatewayResp;
import com.qingka.minimal.xtgl.jcpz.dsrw.service.DsrwYwService;
import com.qingka.minimal.xtgl.jcpz.dsrw.support.redis.DsrwRedisConstants;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class DsrwDktbWorker {
  private static final Logger log = LoggerFactory.getLogger(DsrwDktbWorker.class);
  private static final String RWBM = "dktbbm";
  private static final String RWMC = "daka-sync";
  private static final String RWLX = "dktb";
  private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

  private final DsrwYwService dsrwYwService;
  private final BaitanGateway baitanGateway;
  private final JdbcTemplate jdbcTemplate;
  private final AtomicLong lastRunAt = new AtomicLong(0L);

  public DsrwDktbWorker(DsrwYwService dsrwYwService, BaitanGateway baitanGateway, JdbcTemplate jdbcTemplate) {
    this.dsrwYwService = dsrwYwService;
    this.baitanGateway = baitanGateway;
    this.jdbcTemplate = jdbcTemplate;
  }

  @Scheduled(fixedDelay = 1000)
  public void run() {
    execute("auto", false);
  }

  public boolean runManual() {
    return execute("manual", true);
  }

  private boolean execute(String triggerType, boolean force) {
    if (!dsrwYwService.isRwEnabled(RWBM)) {
      return false;
    }

    long now = System.currentTimeMillis();
    int zxzq = dsrwYwService.getZxzq(RWBM, 600);
    if (!force && now - lastRunAt.get() < zxzq * 1000L) {
      return false;
    }
    lastRunAt.set(now);

    String lockVal = Thread.currentThread().getId() + "-" + now;
    if (!dsrwYwService.tryLock(DsrwRedisConstants.DKTB_SC_LOCK_KEY, lockVal, DsrwRedisConstants.PRODUCER_LOCK_TTL_SEC)) {
      return false;
    }

    long rzid = 0L;
    long ts0 = System.currentTimeMillis();
    int clsl = 0;
    int cgsl = 0;
    int sbsl = 0;
    int changed = 0;
    int unchanged = 0;
    try {
      rzid = dsrwYwService.createRz(RWBM, RWMC, RWLX, triggerType);

      UpstreamCfg cfg = loadUpstreamCfg();

      BalanceSyncResult balanceRet = syncBalance(cfg);
      clsl++;
      if (balanceRet.success()) {
        cgsl++;
      } else {
        sbsl++;
      }

      int batchSize = Math.max(1, dsrwYwService.getPlsl(RWBM, 200));
      List<Map<String, Object>> orders = loadOrders(batchSize);

      for (Map<String, Object> row : orders) {
        clsl++;
        Integer orderId = toInt(row.get("id"), 0);
        OrderSyncResult ret = syncOrder(cfg, row);
        if (ret.success()) {
          cgsl++;
          if (ret.changed()) {
            changed++;
          } else {
            unchanged++;
          }
        } else {
          sbsl++;
          if (orderId != null && orderId > 0) {
            dsrwYwService.addRzmx(rzid, RWBM, orderId, "failed", "sync", ret.msg(), null);
          }
        }
      }

      String msg =
        "daka sync done: orders=" + orders.size() + ", changed=" + changed + ", unchanged=" + unchanged + ", balance=" + balanceRet.money();
      String zt = sbsl > 0 ? (cgsl > 0 ? "partial" : "failed") : "success";
      String mxzt = "success".equals(zt) ? "success" : "failed";
      dsrwYwService.addRzmx(rzid, RWBM, null, mxzt, "summary", msg, null);
      dsrwYwService.finishRz(rzid, zt, clsl, cgsl, sbsl, System.currentTimeMillis() - ts0, msg);
      return true;
    } catch (Exception ex) {
      log.error("task dktb worker failed", ex);
      String err = "daka sync worker failed: " + ex.getMessage();
      if (rzid <= 0) {
        rzid = dsrwYwService.createRz(RWBM, RWMC, RWLX, triggerType);
      }
      dsrwYwService.addRzmx(rzid, RWBM, null, "failed", "summary", err, null);
      dsrwYwService.finishRz(rzid, "failed", Math.max(clsl, 1), cgsl, Math.max(sbsl, 1), System.currentTimeMillis() - ts0, err);
      return true;
    } finally {
      dsrwYwService.unlock(DsrwRedisConstants.DKTB_SC_LOCK_KEY, lockVal);
    }
  }

  private BalanceSyncResult syncBalance(UpstreamCfg cfg) {
    GatewayResp upstream = baitanGateway.getBalance(cfg.baseUrl(), cfg.token(), Map.of());
    if (!upstream.ok()) {
      return new BalanceSyncResult(false, false, "", "sync balance failed: " + upstream.msg());
    }

    String money = extractMoneyText(upstream.raw(), upstream.data());
    if (money.isEmpty()) {
      return new BalanceSyncResult(false, false, "", "sync balance failed: upstream money empty");
    }

    String now = nowText();
    jdbcTemplate.update(
      "UPDATE qingka_wangke_huoyuan SET money=?, endtime=? WHERE hid=? LIMIT 1",
      money,
      now,
      cfg.hid()
    );

    return new BalanceSyncResult(true, !money.equals(text(cfg.money())), money, "ok");
  }

  private OrderSyncResult syncOrder(UpstreamCfg cfg, Map<String, Object> row) {
    Integer id = toInt(row.get("id"), 0);
    if (id == null || id <= 0) {
      return new OrderSyncResult(false, false, "invalid order id");
    }

    Map<String, Object> payload = new LinkedHashMap<>();
    payload.put("id", id);
    payload.put("userName", text(row.get("userName")));
    payload.put("type", text(row.get("type")));
    payload.put("sid", text(row.get("sid")));

    GatewayResp upstream = baitanGateway.querySourceOrder(cfg.baseUrl(), cfg.token(), payload);
    if (!upstream.ok()) {
      return new OrderSyncResult(false, false, "query source order failed: " + upstream.msg());
    }

    Map<String, Object> remote = extractRemoteOrder(upstream.data(), upstream.raw());
    if (remote.isEmpty()) {
      return new OrderSyncResult(false, false, "query source order failed: upstream order empty");
    }

    String oldStatus = text(row.get("status"));
    String oldEndDate = toDateTimeText(row.get("endDate"));

    String newStatus = resolveStatus(remote);
    String newEndDate = resolveEndDate(remote);

    boolean statusChanged = !newStatus.isEmpty() && !newStatus.equals(oldStatus);
    boolean endDateChanged = !newEndDate.isEmpty() && !newEndDate.equals(oldEndDate);

    if (!statusChanged && !endDateChanged) {
      return new OrderSyncResult(true, false, "unchanged");
    }

    if (statusChanged && endDateChanged) {
      jdbcTemplate.update(
        "UPDATE qingka_baitan SET status=?, endDate=? WHERE id=? LIMIT 1",
        newStatus,
        newEndDate,
        id
      );
    } else if (statusChanged) {
      jdbcTemplate.update("UPDATE qingka_baitan SET status=? WHERE id=? LIMIT 1", newStatus, id);
    } else {
      jdbcTemplate.update("UPDATE qingka_baitan SET endDate=? WHERE id=? LIMIT 1", newEndDate, id);
    }
    return new OrderSyncResult(true, true, "changed");
  }

  private List<Map<String, Object>> loadOrders(int limit) {
    return jdbcTemplate.queryForList(
      """
      SELECT id,type,userName,sid,status,endDate
      FROM qingka_baitan
      WHERE endDate IS NULL OR endDate >= DATE_SUB(NOW(), INTERVAL 1 DAY)
      ORDER BY id DESC
      LIMIT ?
      """,
      limit
    );
  }

  private UpstreamCfg loadUpstreamCfg() {
    List<Map<String, Object>> rows = jdbcTemplate.queryForList(
      """
      SELECT hid,name,url,token,status,money
      FROM qingka_wangke_huoyuan
      WHERE LOWER(TRIM(IFNULL(pt,'')))='baitan'
      ORDER BY
        CASE WHEN status='0' OR status=0 THEN 0 ELSE 1 END,
        CASE WHEN TRIM(IFNULL(token,''))<>'' THEN 0 ELSE 1 END,
        hid DESC
      LIMIT 1
      """
    );
    if (rows.isEmpty()) {
      throw new IllegalStateException("missing baitan huoyuan config");
    }
    Map<String, Object> row = rows.get(0);
    Integer hid = toInt(row.get("hid"), 0);
    String baseUrl = normalizeBaseUrl(text(row.get("url")));
    String token = text(row.get("token"));
    if (baseUrl.isEmpty()) {
      throw new IllegalStateException("baitan huoyuan url is empty");
    }
    if (token.isEmpty()) {
      throw new IllegalStateException("baitan huoyuan token is empty");
    }
    return new UpstreamCfg(hid == null ? 0 : hid, baseUrl, token, text(row.get("money")));
  }

  private Map<String, Object> extractRemoteOrder(Object data, Map<String, Object> raw) {
    Map<String, Object> fromData = toFirstMap(data);
    if (!fromData.isEmpty()) {
      return fromData;
    }
    if (raw != null) {
      return toFirstMap(raw.get("data"));
    }
    return Map.of();
  }

  private Map<String, Object> toFirstMap(Object raw) {
    if (raw instanceof Map<?, ?> map) {
      Map<String, Object> out = castMap(map);
      Object nested = out.get("data");
      if (nested instanceof Map<?, ?> nestedMap) {
        return castMap(nestedMap);
      }
      if (nested instanceof List<?> nestedList) {
        for (Object item : nestedList) {
          if (item instanceof Map<?, ?> itemMap) {
            return castMap(itemMap);
          }
        }
      }
      return out;
    }

    if (raw instanceof List<?> list) {
      for (Object item : list) {
        if (item instanceof Map<?, ?> map) {
          return castMap(map);
        }
      }
    }
    return Map.of();
  }

  private Map<String, Object> castMap(Map<?, ?> source) {
    Map<String, Object> out = new LinkedHashMap<>();
    source.forEach((k, v) -> out.put(String.valueOf(k), v));
    return out;
  }

  private String resolveStatus(Map<String, Object> source) {
    String[] keys = { "status", "status_text", "state", "code" };
    for (String key : keys) {
      String v = text(source.get(key));
      if (!v.isEmpty()) {
        return v;
      }
    }
    return "";
  }

  private String resolveEndDate(Map<String, Object> source) {
    String[] keys = { "endDate", "end_time", "endTime", "expireTime", "expiresAt" };
    for (String key : keys) {
      String parsed = toDateTimeText(source.get(key));
      if (!parsed.isEmpty()) {
        return parsed;
      }
    }
    return "";
  }

  private String extractMoneyText(Map<String, Object> raw, Object data) {
    String money = raw == null ? "" : text(raw.get("money"));
    if (!money.isEmpty()) {
      return money;
    }

    if (data instanceof Number || data instanceof String) {
      String text = text(data);
      if (!text.isEmpty()) {
        return text;
      }
    }

    if (data instanceof Map<?, ?> map) {
      String direct = text(map.get("money"));
      if (!direct.isEmpty()) {
        return direct;
      }
      Object nested = map.get("data");
      if (nested instanceof Map<?, ?> nestedMap) {
        String nestedMoney = text(nestedMap.get("money"));
        if (!nestedMoney.isEmpty()) {
          return nestedMoney;
        }
      }
    }
    return "";
  }

  private String normalizeBaseUrl(String baseUrl) {
    String out = text(baseUrl);
    if (out.isEmpty()) {
      return "";
    }
    if (!out.startsWith("http://") && !out.startsWith("https://")) {
      out = "http://" + out;
    }
    String lower = out.toLowerCase(Locale.ROOT);
    if (!lower.contains("/api/v2")) {
      if (!out.endsWith("/")) {
        out = out + "/";
      }
      out = out + "prod-api/api/v2/";
      return out;
    }
    if (!out.endsWith("/")) {
      out = out + "/";
    }
    return out;
  }

  private String toDateTimeText(Object source) {
    if (source == null) {
      return "";
    }
    if (source instanceof LocalDateTime ldt) {
      return ldt.format(DT);
    }
    if (source instanceof LocalDate ld) {
      return ld.atStartOfDay().format(DT);
    }
    if (source instanceof Timestamp ts) {
      return ts.toLocalDateTime().format(DT);
    }

    String text = text(source);
    if (text.isEmpty()) {
      return "";
    }

    String safe = text.replace('T', ' ').trim();
    if (safe.length() > 19) {
      safe = safe.substring(0, 19);
    }

    try {
      if (safe.length() == 10) {
        return LocalDate.parse(safe).atStartOfDay().format(DT);
      }
      return LocalDateTime.parse(safe, DT).format(DT);
    } catch (DateTimeParseException ignore) {
      return "";
    }
  }

  private Integer toInt(Object source, int fallback) {
    if (source == null) {
      return fallback;
    }
    if (source instanceof Number number) {
      return number.intValue();
    }
    try {
      String text = String.valueOf(source).trim();
      if (text.isEmpty()) {
        return fallback;
      }
      return Integer.parseInt(text);
    } catch (Exception ignore) {
      return fallback;
    }
  }

  private String text(Object source) {
    return source == null ? "" : String.valueOf(source).trim();
  }

  private String nowText() {
    return LocalDateTime.now().format(DT);
  }

  private record UpstreamCfg(Integer hid, String baseUrl, String token, String money) {}

  private record BalanceSyncResult(boolean success, boolean changed, String money, String msg) {}

  private record OrderSyncResult(boolean success, boolean changed, String msg) {}
}
