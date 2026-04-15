package com.qingka.minimal.xtgl.jcpz.dsrw.worker;

import com.qingka.minimal.xtgl.jcpz.dsrw.service.DsrwYwService;
import com.qingka.minimal.xtgl.jcpz.dsrw.support.redis.DsrwRedisConstants;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class DsrwTjddScWorker {
  private static final Logger log = LoggerFactory.getLogger(DsrwTjddScWorker.class);
  private static final String RWBM = "tjddbm";
  private static final String RWMC = "提交订单";
  private static final String RWLX = "tjdd";

  private static final String STATUS_CANCELLED = "\u5df2\u53d6\u6d88";
  private static final String STATUS_REFUNDED = "\u5df2\u9000\u6b3e";

  private static final String SQL_RESET_FAILED =
    """
    UPDATE qingka_wangke_order
    SET dockstatus = '0'
    WHERE dockstatus = '2'
      AND status NOT IN (?, ?)
    """;

  private static final String SQL_CANDIDATE =
    """
    SELECT oid
    FROM qingka_wangke_order
    WHERE dockstatus = '0'
      AND status NOT IN (?, ?)
    ORDER BY oid ASC
    LIMIT ?
    """;

  private final StringRedisTemplate redisTemplate;
  private final JdbcTemplate jdbcTemplate;
  private final DsrwYwService dsrwYwService;
  private final AtomicLong lastRunAt = new AtomicLong(0L);
  private final AtomicLong lastResetAt = new AtomicLong(0L);

  public DsrwTjddScWorker(
    StringRedisTemplate redisTemplate,
    JdbcTemplate jdbcTemplate,
    DsrwYwService dsrwYwService
  ) {
    this.redisTemplate = redisTemplate;
    this.jdbcTemplate = jdbcTemplate;
    this.dsrwYwService = dsrwYwService;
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
    maybeResetFailedOrders(now);

    int zxzq = dsrwYwService.getZxzq(RWBM, 10);
    if (!force && now - lastRunAt.get() < zxzq * 1000L) {
      return false;
    }
    lastRunAt.set(now);

    String lockVal = Thread.currentThread().getId() + "-" + now;
    if (!dsrwYwService.tryLock(DsrwRedisConstants.TJDD_SC_LOCK_KEY, lockVal, DsrwRedisConstants.PRODUCER_LOCK_TTL_SEC)) {
      return false;
    }

    long rzid = 0L;
    long ts0 = System.currentTimeMillis();
    try {
      int refillTrigger = dsrwYwService.getQueueRefillTrigger(
        RWBM,
        DsrwRedisConstants.QUEUE_REFILL_TRIGGER_DEFAULT
      );
      int currentLen = safeLen(DsrwRedisConstants.TJDD_DUILIE_KEY);
      if (currentLen >= refillTrigger) {
        return force;
      }

      int need = Math.max(0, DsrwRedisConstants.QUEUE_TARGET_SIZE - currentLen);
      if (need <= 0) {
        return force;
      }

      int plsl = dsrwYwService.getPlsl(RWBM, 200);
      int pull = Math.min(DsrwRedisConstants.FETCH_LIMIT_CAP, Math.max(need * 2, plsl));
      List<Integer> oids = jdbcTemplate.queryForList(
        SQL_CANDIDATE,
        Integer.class,
        STATUS_CANCELLED,
        STATUS_REFUNDED,
        pull
      );

      int enqueued = 0;
      for (Integer oid : oids) {
        if (oid == null || enqueued >= need) {
          continue;
        }
        String oidStr = String.valueOf(oid);
        Long added = redisTemplate.opsForSet().add(DsrwRedisConstants.TJDD_QUCHONG_KEY, oidStr);
        if (added != null && added > 0) {
          redisTemplate.opsForList().leftPush(DsrwRedisConstants.TJDD_DUILIE_KEY, oidStr);
          enqueued++;
        }
      }

      if (enqueued <= 0) {
        return force;
      }

      rzid = dsrwYwService.createRz(RWBM, RWMC, RWLX, triggerType);
      String msg = "扫描候选：" + oids.size() + " 条，成功入队：" + enqueued + " 条，当前队列：" + safeLen(DsrwRedisConstants.TJDD_DUILIE_KEY);
      dsrwYwService.addRzmx(rzid, RWBM, null, "success", "summary", msg, null);
      dsrwYwService.finishRz(rzid, "success", enqueued, enqueued, 0, System.currentTimeMillis() - ts0, msg);
      return true;
    } catch (Exception e) {
      log.error("督赛事务 提交订单 生产者执行异常", e);
      String err = "生产者执行异常：" + e.getMessage();
      if (rzid <= 0) {
        rzid = dsrwYwService.createRz(RWBM, RWMC, RWLX, triggerType);
      }
      dsrwYwService.addRzmx(rzid, RWBM, null, "failed", "summary", err, null);
      dsrwYwService.finishRz(rzid, "failed", 0, 0, 1, System.currentTimeMillis() - ts0, err);
      return true;
    } finally {
      dsrwYwService.unlock(DsrwRedisConstants.TJDD_SC_LOCK_KEY, lockVal);
    }
  }

  private void maybeResetFailedOrders(long nowMs) {
    if (nowMs - lastResetAt.get() < 300_000L) {
      return;
    }
    lastResetAt.set(nowMs);
    try {
      int changed = jdbcTemplate.update(SQL_RESET_FAILED, STATUS_CANCELLED, STATUS_REFUNDED);
      if (changed > 0) {
        log.info("督赛事务 提交订单 失败重置完成，影响订单数={}", changed);
      }
    } catch (Exception e) {
      log.warn("督赛事务 提交订单 失败重置异常：{}", e.getMessage());
    }
  }

  private int safeLen(String key) {
    Long len = redisTemplate.opsForList().size(key);
    return len == null ? 0 : len.intValue();
  }
}