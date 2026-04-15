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
public class DsrwPlbsScWorker {
  private static final Logger log = LoggerFactory.getLogger(DsrwPlbsScWorker.class);
  private static final String RWBM = "plbsbm";
  private static final String CFG_RWBM = "jdtbbm";
  private static final String RWMC = "批量补刷";
  private static final String RWLX = "plbs";

  private static final String STATUS_WAIT_REPAIR = "\u5f85\u91cd\u5237";

  private static final String SQL_CANDIDATE =
    """
    SELECT o.oid
    FROM qingka_wangke_order o
    WHERE o.dockstatus = '1'
      AND o.status = ?
    ORDER BY o.oid ASC
    LIMIT ?
    """;

  private final StringRedisTemplate redisTemplate;
  private final JdbcTemplate jdbcTemplate;
  private final DsrwYwService dsrwYwService;
  private final AtomicLong lastRunAt = new AtomicLong(0L);

  public DsrwPlbsScWorker(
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
    if (!dsrwYwService.isRwEnabled(CFG_RWBM)) {
      return false;
    }

    long now = System.currentTimeMillis();
    int zxzq = dsrwYwService.getZxzq(CFG_RWBM, 60);
    if (!force && now - lastRunAt.get() < zxzq * 1000L) {
      return false;
    }
    lastRunAt.set(now);

    String lockVal = Thread.currentThread().getId() + "-" + now;
    if (!dsrwYwService.tryLock(DsrwRedisConstants.PLBS_SC_LOCK_KEY, lockVal, DsrwRedisConstants.PRODUCER_LOCK_TTL_SEC)) {
      return false;
    }

    long rzid = 0L;
    long ts0 = System.currentTimeMillis();
    try {
      int refillTrigger = dsrwYwService.getQueueRefillTrigger(
        CFG_RWBM,
        DsrwRedisConstants.QUEUE_REFILL_TRIGGER_DEFAULT
      );
      int currentLen = safeLen(DsrwRedisConstants.PLBS_DUILIE_KEY);
      if (currentLen >= refillTrigger) {
        return force;
      }

      int need = Math.max(0, DsrwRedisConstants.QUEUE_TARGET_SIZE - currentLen);
      if (need <= 0) {
        return force;
      }

      int plsl = dsrwYwService.getPlsl(CFG_RWBM, 500);
      int pull = Math.min(DsrwRedisConstants.FETCH_LIMIT_CAP, Math.max(need * 2, plsl));
      List<Integer> oids = jdbcTemplate.queryForList(candidateSql(), Integer.class, STATUS_WAIT_REPAIR, pull);

      int enqueued = 0;
      for (Integer oid : oids) {
        if (oid == null || enqueued >= need) {
          continue;
        }
        String oidStr = String.valueOf(oid);
        Long added = redisTemplate.opsForSet().add(DsrwRedisConstants.PLBS_QUCHONG_KEY, oidStr);
        if (added != null && added > 0) {
          redisTemplate.opsForList().leftPush(DsrwRedisConstants.PLBS_DUILIE_KEY, oidStr);
          enqueued++;
        }
      }

      if (enqueued <= 0) {
        return force;
      }

      rzid = dsrwYwService.createRz(RWBM, RWMC, RWLX, triggerType);
      String msg = "扫描候选：" + oids.size() + " 条，成功入队：" + enqueued + " 条，当前队列：" + safeLen(DsrwRedisConstants.PLBS_DUILIE_KEY);
      dsrwYwService.addRzmx(rzid, RWBM, null, "success", "summary", msg, null);
      dsrwYwService.finishRz(rzid, "success", enqueued, enqueued, 0, System.currentTimeMillis() - ts0, msg);
      return true;
    } catch (Exception e) {
      log.error("督赛事务 批量补刷 生产者执行异常", e);
      String err = "生产者执行异常：" + e.getMessage();
      if (rzid <= 0) {
        rzid = dsrwYwService.createRz(RWBM, RWMC, RWLX, triggerType);
      }
      dsrwYwService.addRzmx(rzid, RWBM, null, "failed", "summary", err, null);
      dsrwYwService.finishRz(rzid, "failed", 0, 0, 1, System.currentTimeMillis() - ts0, err);
      return true;
    } finally {
      dsrwYwService.unlock(DsrwRedisConstants.PLBS_SC_LOCK_KEY, lockVal);
    }
  }

  private int safeLen(String key) {
    Long len = redisTemplate.opsForList().size(key);
    return len == null ? 0 : len.intValue();
  }

  private String candidateSql() {
    if (dsrwYwService.hasHuoyuanOrderSyncColumn()) {
      return SQL_CANDIDATE.replace(
        "ORDER BY o.oid ASC",
        """
          AND EXISTS (
            SELECT 1
            FROM qingka_wangke_huoyuan h
            WHERE h.hid = o.hid
              AND COALESCE(h.order_sync_kg, 1) = 1
          )
        ORDER BY o.oid ASC"""
      );
    }
    return SQL_CANDIDATE.replace(
      "ORDER BY o.oid ASC",
      "AND EXISTS (SELECT 1 FROM qingka_wangke_huoyuan h WHERE h.hid = o.hid)\nORDER BY o.oid ASC"
    );
  }
}