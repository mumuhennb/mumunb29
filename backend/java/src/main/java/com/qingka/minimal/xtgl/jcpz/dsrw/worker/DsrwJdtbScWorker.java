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
public class DsrwJdtbScWorker {
  private static final Logger log = LoggerFactory.getLogger(DsrwJdtbScWorker.class);
  private static final String RWBM = "jdtbbm";
  private static final String RWMC = "同步进度";
  private static final String RWLX = "jdtb";

  private static final String SQL_CANDIDATE =
    """
    SELECT o.oid
    FROM qingka_wangke_order o
    WHERE o.dockstatus = '1'
      AND o.status NOT IN ('已完成','已完结','已考试','已取消','已退款')
      AND EXISTS (SELECT 1 FROM qingka_wangke_huoyuan h WHERE h.hid = o.hid)
    ORDER BY o.oid DESC
    LIMIT ?
    """;

  private final StringRedisTemplate redisTemplate;
  private final JdbcTemplate jdbcTemplate;
  private final DsrwYwService dsrwYwService;
  private final AtomicLong lastRunAt = new AtomicLong(0L);

  public DsrwJdtbScWorker(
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
    int zxzq = dsrwYwService.getZxzq(RWBM, 60);
    if (!force && now - lastRunAt.get() < zxzq * 1000L) {
      return false;
    }
    lastRunAt.set(now);

    String lockVal = Thread.currentThread().getId() + "-" + now;
    if (!dsrwYwService.tryLock(DsrwRedisConstants.JDTB_SC_LOCK_KEY, lockVal, DsrwRedisConstants.PRODUCER_LOCK_TTL_SEC)) {
      return false;
    }

    long rzid = 0L;
    long ts0 = System.currentTimeMillis();
    try {
      rzid = dsrwYwService.createRz(RWBM, RWMC, RWLX, triggerType);
      int currentLen = safeLen(DsrwRedisConstants.JDTB_DUILIE_KEY);
      if (currentLen >= DsrwRedisConstants.QUEUE_MIN_THRESHOLD) {
        String msg = "队列达到触发阈值，跳过补货，当前队列：" + currentLen;
        dsrwYwService.addRzmx(rzid, RWBM, null, "skipped", "summary", msg, null);
        dsrwYwService.finishRz(rzid, "skipped", 0, 0, 0, System.currentTimeMillis() - ts0, msg);
        return true;
      }

      int need = Math.max(0, DsrwRedisConstants.QUEUE_TARGET_SIZE - currentLen);
      if (need <= 0) {
        String msg = "队列充足，无需补货";
        dsrwYwService.addRzmx(rzid, RWBM, null, "skipped", "summary", msg, null);
        dsrwYwService.finishRz(rzid, "skipped", 0, 0, 0, System.currentTimeMillis() - ts0, msg);
        return true;
      }

      int plsl = dsrwYwService.getPlsl(RWBM, 500);
      int pull = Math.min(DsrwRedisConstants.FETCH_LIMIT_CAP, Math.max(need * 2, plsl));
      List<Integer> oids = jdbcTemplate.queryForList(SQL_CANDIDATE, Integer.class, pull);

      int enqueued = 0;
      for (Integer oid : oids) {
        if (oid == null) {
          continue;
        }
        if (enqueued >= need) {
          dsrwYwService.addRzmx(rzid, RWBM, oid, "skipped", "sync", "本轮已达到补货上限，未入队", null);
          continue;
        }
        String oidStr = String.valueOf(oid);
        Long added = redisTemplate.opsForSet().add(DsrwRedisConstants.JDTB_QUCHONG_KEY, oidStr);
        if (added != null && added > 0) {
          redisTemplate.opsForList().leftPush(DsrwRedisConstants.JDTB_DUILIE_KEY, oidStr);
          enqueued++;
          dsrwYwService.addRzmx(rzid, RWBM, oid, "success", "sync", "订单已入队，等待进度同步", null);
        } else {
          dsrwYwService.addRzmx(rzid, RWBM, oid, "skipped", "sync", "订单已在队列中，跳过入队", null);
        }
      }

      String msg = "扫描候选：" + oids.size() + " 条，成功入队：" + enqueued + " 条，当前队列：" + safeLen(DsrwRedisConstants.JDTB_DUILIE_KEY);
      dsrwYwService.addRzmx(rzid, RWBM, null, "success", "summary", msg, null);
      dsrwYwService.finishRz(rzid, "success", enqueued, enqueued, 0, System.currentTimeMillis() - ts0, msg);
      return true;
    } catch (Exception e) {
      log.error("督赛事务 同步进度 生产者执行异常", e);
      String err = "生产者执行异常：" + e.getMessage();
      dsrwYwService.addRzmx(rzid, RWBM, null, "failed", "summary", err, null);
      dsrwYwService.finishRz(rzid, "failed", 0, 0, 1, System.currentTimeMillis() - ts0, err);
      return true;
    } finally {
      dsrwYwService.unlock(DsrwRedisConstants.JDTB_SC_LOCK_KEY, lockVal);
    }
  }

  private int safeLen(String key) {
    Long len = redisTemplate.opsForList().size(key);
    return len == null ? 0 : len.intValue();
  }
}
