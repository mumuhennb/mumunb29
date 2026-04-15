package com.qingka.minimal.xtgl.jcpz.dsrw.worker;

import com.qingka.minimal.ddlb.service.DdlbService;
import com.qingka.minimal.xtgl.jcpz.dsrw.service.DsrwYwService;
import com.qingka.minimal.xtgl.jcpz.dsrw.support.redis.DsrwRedisConstants;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class DsrwTjddXfWorker {
  private static final Logger log = LoggerFactory.getLogger(DsrwTjddXfWorker.class);
  private static final String RWBM = "tjddbm";
  private static final String RWMC = "提交订单";
  private static final String RWLX = "tjdd";
  private static final long REDIS_WARN_COOLDOWN_MS = 30_000L;

  private static final String BUSY_TEXT = "系统繁忙";

  private final StringRedisTemplate redisTemplate;
  private final DdlbService ddlbService;
  private final DsrwYwService dsrwYwService;
  private volatile long lastRedisWarnTs = 0L;
  private volatile long redisUnavailableUntilTs = 0L;

  public DsrwTjddXfWorker(
    StringRedisTemplate redisTemplate,
    DdlbService ddlbService,
    DsrwYwService dsrwYwService
  ) {
    this.redisTemplate = redisTemplate;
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
    if (!dsrwYwService.isRwEnabled(RWBM)) {
      return false;
    }
    if (shouldSkipRedisOps()) {
      return false;
    }
    drainDelayQueue();
    int batchSize = resolveConsumeBatchSize();
    List<String> oidList = dsrwYwService.popQueueBatch(DsrwRedisConstants.TJDD_DUILIE_KEY, batchSize);
    if (oidList.isEmpty()) {
      return false;
    }
    boolean processed = false;
    for (String oidStr : oidList) {
      if (oidStr == null || oidStr.isBlank()) {
        continue;
      }
      processed = processOne(triggerType, oidStr) || processed;
    }
    return processed;
  }

  private boolean processOne(String triggerType, String oidStr) {
    long rzid = dsrwYwService.createRz(RWBM, RWMC, RWLX, triggerType);
    long ts0 = System.currentTimeMillis();
    Integer oid = toIntOrNull(oidStr);
    if (oid == null || oid <= 0) {
      dsrwYwService.addRzmx(rzid, RWBM, null, "failed", "submit", "无效订单ID：" + oidStr, null);
      dsrwYwService.finishRz(rzid, "failed", 1, 0, 1, System.currentTimeMillis() - ts0, "无效订单ID");
      return true;
    }

    try {
      redisTemplate.opsForSet().remove(DsrwRedisConstants.TJDD_QUCHONG_KEY, oidStr);
      Map<String, Object> ret = ddlbService.redock(1, oid);
      int code = toInt(ret == null ? null : ret.get("code"), -1);
      String msg = safeMsg(ret, "提交失败");
      if (code == 1) {
        clearRetryState(oidStr);
        dsrwYwService.addRzmx(rzid, RWBM, oid, "success", "submit", msg, null);
        dsrwYwService.finishRz(rzid, "success", 1, 1, 0, System.currentTimeMillis() - ts0, msg);
        return true;
      }

      if (isRetryableMessage(msg)) {
        requeueWithBackoff(
          oidStr,
          msg.contains(BUSY_TEXT) ? DsrwRedisConstants.BASE_DELAY_BUSY : DsrwRedisConstants.BASE_DELAY_ERROR
        );
        dsrwYwService.addRzmx(rzid, RWBM, oid, "failed", "retry", msg, null);
        dsrwYwService.finishRz(rzid, "partial", 1, 0, 1, System.currentTimeMillis() - ts0, msg);
      } else {
        clearRetryState(oidStr);
        dsrwYwService.addRzmx(rzid, RWBM, oid, "failed", "submit", msg, null);
        dsrwYwService.finishRz(rzid, "failed", 1, 0, 1, System.currentTimeMillis() - ts0, msg);
      }
      return true;
    } catch (Exception e) {
      log.error("督赛事务 提交订单 消费者执行异常，oid={}", oid, e);
      requeueWithBackoff(oidStr, DsrwRedisConstants.BASE_DELAY_ERROR);
      String err = "处理异常：" + e.getMessage();
      dsrwYwService.addRzmx(rzid, RWBM, oid, "failed", "retry", err, null);
      dsrwYwService.finishRz(rzid, "partial", 1, 0, 1, System.currentTimeMillis() - ts0, err);
      return true;
    }
  }

  private int resolveConsumeBatchSize() {
    int configured = dsrwYwService.getPlsl(RWBM, DsrwRedisConstants.CONSUMER_BATCH_DEFAULT);
    int capped = Math.min(configured, DsrwRedisConstants.CONSUMER_BATCH_MAX);
    return Math.max(DsrwRedisConstants.CONSUMER_BATCH_MIN, capped);
  }

  private void drainDelayQueue() {
    dsrwYwService.drainDueDelayQueue(
      DsrwRedisConstants.TJDD_YANCHI_KEY,
      DsrwRedisConstants.TJDD_DUILIE_KEY,
      DsrwRedisConstants.TJDD_QUCHONG_KEY,
      DsrwRedisConstants.DUE_BATCH
    );
  }

  private void requeueWithBackoff(String oidStr, int baseDelay) {
    try {
      long retry = redisTemplate.opsForHash().increment(DsrwRedisConstants.TJDD_CISHU_KEY, oidStr, 1);
      int maxRetry = dsrwYwService.getZdcs(RWBM, DsrwRedisConstants.MAX_RETRY_PER_OID);
      if (retry > maxRetry) {
        redisTemplate.opsForList().leftPush(DsrwRedisConstants.TJDD_SIXIN_KEY, oidStr);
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
      redisTemplate.opsForZSet().add(DsrwRedisConstants.TJDD_YANCHI_KEY, oidStr, readyAt);
      redisTemplate.opsForSet().add(DsrwRedisConstants.TJDD_QUCHONG_KEY, oidStr);
    } catch (Exception ex) {
      logRedisUnavailable("requeueWithBackoff(tjdd)", ex);
    }
  }

  private void clearRetryState(String oidStr) {
    try {
      redisTemplate.opsForSet().remove(DsrwRedisConstants.TJDD_QUCHONG_KEY, oidStr);
      redisTemplate.opsForHash().delete(DsrwRedisConstants.TJDD_CISHU_KEY, oidStr);
      redisTemplate.opsForZSet().remove(DsrwRedisConstants.TJDD_YANCHI_KEY, oidStr);
    } catch (Exception ex) {
      logRedisUnavailable("clearRetryState(tjdd)", ex);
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
}
