package com.qingka.minimal.xtgl.jcpz.dsrw.worker;

import com.qingka.minimal.ddlb.service.DdlbService;
import com.qingka.minimal.xtgl.jcpz.dsrw.service.DsrwYwService;
import com.qingka.minimal.xtgl.jcpz.dsrw.support.DsrwOrderChangeHelper;
import com.qingka.minimal.xtgl.jcpz.dsrw.support.redis.DsrwRedisConstants;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class DsrwPltbXfWorker {
  private static final Logger log = LoggerFactory.getLogger(DsrwPltbXfWorker.class);
  private static final String RWBM = "pltbbm";
  private static final String CFG_RWBM = "jdtbbm";
  private static final String RWMC = "批量同步";
  private static final String RWLX = "pltb";
  private static final long REDIS_WARN_COOLDOWN_MS = 30_000L;

  private static final String BUSY_TEXT = "系统繁忙";

  private final StringRedisTemplate redisTemplate;
  private final JdbcTemplate jdbcTemplate;
  private final DdlbService ddlbService;
  private final DsrwYwService dsrwYwService;
  private volatile long lastRedisWarnTs = 0L;
  private volatile long redisUnavailableUntilTs = 0L;

  public DsrwPltbXfWorker(
    StringRedisTemplate redisTemplate,
    JdbcTemplate jdbcTemplate,
    DdlbService ddlbService,
    DsrwYwService dsrwYwService
  ) {
    this.redisTemplate = redisTemplate;
    this.jdbcTemplate = jdbcTemplate;
    this.ddlbService = ddlbService;
    this.dsrwYwService = dsrwYwService;
  }

  @Scheduled(fixedDelay = 1000)
  public void run() {
    execute("auto");
  }

  public boolean runManual() {
    return execute("manual");
  }

  private boolean execute(String triggerType) {
    if (!dsrwYwService.isRwEnabled(CFG_RWBM)) {
      return false;
    }
    if (shouldSkipRedisOps()) {
      return false;
    }
    drainDelayQueue();

    String oidStr;
    try {
      oidStr = redisTemplate.opsForList().rightPop(DsrwRedisConstants.PLTB_DUILIE_KEY);
    } catch (Exception ex) {
      logRedisUnavailable("rightPop(pltb)", ex);
      return false;
    }
    if (oidStr == null || oidStr.isBlank()) {
      return false;
    }

    long rzid = dsrwYwService.createRz(RWBM, RWMC, RWLX, triggerType);
    long ts0 = System.currentTimeMillis();
    Integer oid = toIntOrNull(oidStr);
    if (oid == null || oid <= 0) {
      dsrwYwService.addRzmx(rzid, RWBM, null, "failed", "sync", "无效订单ID：" + oidStr, null);
      dsrwYwService.finishRz(rzid, "failed", 1, 0, 1, System.currentTimeMillis() - ts0, "无效订单ID");
      return true;
    }

    try {
      redisTemplate.opsForSet().remove(DsrwRedisConstants.PLTB_QUCHONG_KEY, oidStr);
      Map<String, Object> before = loadOrderSnapshot(oid);

      Map<String, Object> ret = ddlbService.syncOrder(1, oid);
      int code = toInt(ret == null ? null : ret.get("code"), -1);
      String msg = safeMsg(ret, "同步失败");

      Map<String, Object> after = loadOrderSnapshot(oid);
      Map<String, Object> changePayload = DsrwOrderChangeHelper.buildChangePayload(before, after);
      String xqjson = DsrwOrderChangeHelper.toJson(changePayload);
      String detailMsg = msg;

      if (code == 1) {
        clearRetryState(oidStr);
        dsrwYwService.addRzmx(rzid, RWBM, oid, "success", "sync", detailMsg, xqjson);
        dsrwYwService.finishRz(rzid, "success", 1, 1, 0, System.currentTimeMillis() - ts0, detailMsg);
        return true;
      }

      if (isRetryableMessage(msg)) {
        requeueWithBackoff(
          oidStr,
          msg.contains(BUSY_TEXT) ? DsrwRedisConstants.BASE_DELAY_BUSY : DsrwRedisConstants.BASE_DELAY_ERROR
        );
        dsrwYwService.addRzmx(rzid, RWBM, oid, "failed", "retry", detailMsg, xqjson);
        dsrwYwService.finishRz(rzid, "partial", 1, 0, 1, System.currentTimeMillis() - ts0, detailMsg);
      } else {
        clearRetryState(oidStr);
        dsrwYwService.addRzmx(rzid, RWBM, oid, "failed", "sync", detailMsg, xqjson);
        dsrwYwService.finishRz(rzid, "failed", 1, 0, 1, System.currentTimeMillis() - ts0, detailMsg);
      }
      return true;
    } catch (Exception e) {
      log.error("督赛事务 批量同步 消费者执行异常，oid={}", oid, e);
      requeueWithBackoff(oidStr, DsrwRedisConstants.BASE_DELAY_ERROR);
      Map<String, Object> after = loadOrderSnapshot(oid);
      Map<String, Object> changePayload = DsrwOrderChangeHelper.buildChangePayload(null, after);
      String xqjson = DsrwOrderChangeHelper.toJson(changePayload);
      String err = "处理异常：" + e.getMessage();
      dsrwYwService.addRzmx(rzid, RWBM, oid, "failed", "retry", err, xqjson);
      dsrwYwService.finishRz(rzid, "partial", 1, 0, 1, System.currentTimeMillis() - ts0, err);
      return true;
    }
  }

  private void drainDelayQueue() {
    try {
      long now = System.currentTimeMillis() / 1000;
      Set<String> due = redisTemplate
        .opsForZSet()
        .rangeByScore(DsrwRedisConstants.PLTB_YANCHI_KEY, 0, now, 0, DsrwRedisConstants.DUE_BATCH);
      if (due == null || due.isEmpty()) {
        return;
      }

      for (String oid : due) {
        redisTemplate.opsForZSet().remove(DsrwRedisConstants.PLTB_YANCHI_KEY, oid);
        redisTemplate.opsForList().leftPush(DsrwRedisConstants.PLTB_DUILIE_KEY, oid);
        redisTemplate.opsForSet().add(DsrwRedisConstants.PLTB_QUCHONG_KEY, oid);
      }
    } catch (Exception ex) {
      logRedisUnavailable("drainDelayQueue(pltb)", ex);
    }
  }

  private void requeueWithBackoff(String oidStr, int baseDelay) {
    try {
      long retry = redisTemplate.opsForHash().increment(DsrwRedisConstants.PLTB_CISHU_KEY, oidStr, 1);
      int maxRetry = dsrwYwService.getZdcs(CFG_RWBM, DsrwRedisConstants.MAX_RETRY_PER_OID);
      if (retry > maxRetry) {
        redisTemplate.opsForList().leftPush(DsrwRedisConstants.PLTB_SIXIN_KEY, oidStr);
        clearRetryState(oidStr);
        return;
      }

      int backoff = (int) (baseDelay * Math.pow(2, Math.max(0, retry - 1)));
      if (backoff > DsrwRedisConstants.MAX_REQUEUE_DELAY) {
        backoff = DsrwRedisConstants.MAX_REQUEUE_DELAY;
      }
      int jitter = (int) Math.round(backoff * DsrwRedisConstants.JITTER_RATIO);
      int delay = Math.max(5, backoff + ThreadLocalRandom.current().nextInt(-jitter, jitter + 1));
      long readyAt = (System.currentTimeMillis() / 1000) + delay;
      redisTemplate.opsForZSet().add(DsrwRedisConstants.PLTB_YANCHI_KEY, oidStr, readyAt);
      redisTemplate.opsForSet().add(DsrwRedisConstants.PLTB_QUCHONG_KEY, oidStr);
    } catch (Exception ex) {
      logRedisUnavailable("requeueWithBackoff(pltb)", ex);
    }
  }

  private void clearRetryState(String oidStr) {
    try {
      redisTemplate.opsForSet().remove(DsrwRedisConstants.PLTB_QUCHONG_KEY, oidStr);
      redisTemplate.opsForHash().delete(DsrwRedisConstants.PLTB_CISHU_KEY, oidStr);
      redisTemplate.opsForZSet().remove(DsrwRedisConstants.PLTB_YANCHI_KEY, oidStr);
    } catch (Exception ex) {
      logRedisUnavailable("clearRetryState(pltb)", ex);
    }
  }

  private void logRedisUnavailable(String action, Exception ex) {
    long now = System.currentTimeMillis();
    redisUnavailableUntilTs = now + REDIS_WARN_COOLDOWN_MS;
    if (now - lastRedisWarnTs < REDIS_WARN_COOLDOWN_MS) {
      return;
    }
    lastRedisWarnTs = now;
    log.warn("Redis unavailable, action={}, reason={}", action, ex.getMessage());
  }

  private boolean shouldSkipRedisOps() {
    return System.currentTimeMillis() < redisUnavailableUntilTs;
  }

  private boolean isRetryableMessage(String msg) {
    String s = msg == null ? "" : msg.toLowerCase(Locale.ROOT);
    return s.contains(BUSY_TEXT) || s.contains("timeout") || s.contains("timed out") || s.contains("超时") || s.contains("网络");
  }

  private int toInt(Object v, int def) {
    Integer n = toIntOrNull(v);
    return n == null ? def : n;
  }

  private Integer toIntOrNull(Object v) {
    if (v == null) {
      return null;
    }
    if (v instanceof Number n) {
      return n.intValue();
    }
    try {
      String text = String.valueOf(v).trim();
      if (text.isEmpty()) {
        return null;
      }
      return Integer.parseInt(text);
    } catch (Exception ignore) {
      return null;
    }
  }

  private String safeMsg(Map<String, Object> ret, String def) {
    if (ret == null) {
      return def;
    }
    Object m1 = ret.get("msg");
    if (m1 != null && !String.valueOf(m1).isBlank()) {
      return String.valueOf(m1);
    }
    Object m2 = ret.get("message");
    if (m2 != null && !String.valueOf(m2).isBlank()) {
      return String.valueOf(m2);
    }
    return def;
  }

  private Map<String, Object> loadOrderSnapshot(Integer oid) {
    if (oid == null || oid <= 0) {
      return Map.of();
    }
    try {
      List<Map<String, Object>> rows = jdbcTemplate.queryForList(
        "SELECT oid,process,remarks,status FROM qingka_wangke_order WHERE oid=? LIMIT 1",
        oid
      );
      return rows.isEmpty() ? Map.of() : rows.get(0);
    } catch (Exception ignore) {
      return Map.of();
    }
  }
}
