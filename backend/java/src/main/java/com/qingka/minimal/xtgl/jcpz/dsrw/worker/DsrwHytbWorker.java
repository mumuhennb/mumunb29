package com.qingka.minimal.xtgl.jcpz.dsrw.worker;

import com.qingka.minimal.xtgl.jcpz.dsrw.service.DsrwHuoyuanSyncService;
import com.qingka.minimal.xtgl.jcpz.dsrw.service.DsrwYwService;
import com.qingka.minimal.xtgl.jcpz.dsrw.support.redis.DsrwRedisConstants;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class DsrwHytbWorker {
  private static final Logger log = LoggerFactory.getLogger(DsrwHytbWorker.class);
  private static final String RWBM = "hytbbm";
  private static final String RWMC = "货源同步";
  private static final String RWLX = "hytb";

  private final DsrwYwService dsrwYwService;
  private final DsrwHuoyuanSyncService dsrwHuoyuanSyncService;
  private final JdbcTemplate jdbcTemplate;
  private final AtomicLong lastRunAt = new AtomicLong(0L);

  public DsrwHytbWorker(
    DsrwYwService dsrwYwService,
    DsrwHuoyuanSyncService dsrwHuoyuanSyncService,
    JdbcTemplate jdbcTemplate
  ) {
    this.dsrwYwService = dsrwYwService;
    this.dsrwHuoyuanSyncService = dsrwHuoyuanSyncService;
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
    int zxzq = dsrwYwService.getZxzq(RWBM, 300);
    if (!force && now - lastRunAt.get() < zxzq * 1000L) {
      return false;
    }
    lastRunAt.set(now);

    String lockVal = Thread.currentThread().getId() + "-" + now;
    if (!dsrwYwService.tryLock(DsrwRedisConstants.HYTB_SC_LOCK_KEY, lockVal, DsrwRedisConstants.PRODUCER_LOCK_TTL_SEC)) {
      return false;
    }

    long rzid = 0L;
    long ts0 = System.currentTimeMillis();
    try {
      List<Integer> ids = loadMonitorHuoyuanIds();
      if (ids.isEmpty()) {
        return force;
      }

      Map<String, Object> result = dsrwHuoyuanSyncService.syncByConfigAsSystem(ids);
      int total = intValue(result.get("total"), ids.size());
      int success = intValue(result.get("success"), 0);
      int failed = intValue(result.get("failed"), 0);
      int skipped = intValue(result.get("skipped"), 0);
      int changed = intValue(result.get("changed"), 0);

      if (failed <= 0 && changed <= 0) {
        return force;
      }

      String msg = "货源同步完成：总计 " + total + "，成功" + success + "，失败" + failed + "，跳过" + skipped + "，变更" + changed;
      String zt = failed > 0 ? (success > 0 ? "partial" : "failed") : "success";
      String mxzt = "success".equals(zt) ? "success" : "failed";

      rzid = dsrwYwService.createRz(RWBM, RWMC, RWLX, triggerType);
      dsrwYwService.addRzmx(rzid, RWBM, null, mxzt, "summary", msg, null);
      dsrwYwService.finishRz(rzid, zt, total, success, failed, System.currentTimeMillis() - ts0, msg);
      return true;
    } catch (Exception e) {
      log.error("督赛事务 货源同步 执行异常", e);
      String err = "执行异常：" + e.getMessage();
      if (rzid <= 0) {
        rzid = dsrwYwService.createRz(RWBM, RWMC, RWLX, triggerType);
      }
      dsrwYwService.addRzmx(rzid, RWBM, null, "failed", "summary", err, null);
      dsrwYwService.finishRz(rzid, "failed", 0, 0, 1, System.currentTimeMillis() - ts0, err);
      return true;
    } finally {
      dsrwYwService.unlock(DsrwRedisConstants.HYTB_SC_LOCK_KEY, lockVal);
    }
  }

  private List<Integer> loadMonitorHuoyuanIds() {
    List<Map<String, Object>> rows = jdbcTemplate.queryForList(
      "SELECT hyid FROM qingka_wangke_class_config ORDER BY id DESC LIMIT 1"
    );
    if (rows.isEmpty()) {
      return List.of();
    }
    String hyid = rows.get(0).get("hyid") == null ? "" : String.valueOf(rows.get(0).get("hyid"));
    if (hyid.isBlank()) {
      return List.of();
    }

    Set<Integer> ids = new LinkedHashSet<>();
    for (String part : hyid.split("[,\\uFF0C;\\uFF1B\\s]+")) {
      if (part == null || part.isBlank()) {
        continue;
      }
      try {
        int hid = Integer.parseInt(part.trim());
        if (hid > 0) {
          ids.add(hid);
        }
      } catch (Exception ignore) {
        // ignore invalid ids
      }
    }
    return new ArrayList<>(ids);
  }

  private int intValue(Object value, int def) {
    if (value == null) {
      return def;
    }
    if (value instanceof Number number) {
      return number.intValue();
    }
    try {
      String text = String.valueOf(value).trim();
      if (text.isEmpty()) {
        return def;
      }
      return Integer.parseInt(text);
    } catch (Exception ignore) {
      return def;
    }
  }
}