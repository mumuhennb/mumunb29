package com.qingka.minimal.xtgl.jcpz.dsrw.worker;

import com.qingka.minimal.xtgl.jcpz.dsrw.dao.DsrwDao;
import com.qingka.minimal.xtgl.jcpz.dsrw.service.DsrwYwService;
import com.qingka.minimal.xtgl.jcpz.dsrw.support.redis.DsrwRedisConstants;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class DsrwLogCleanupWorker {
  private static final Logger log = LoggerFactory.getLogger(DsrwLogCleanupWorker.class);

  private final DsrwDao dsrwDao;
  private final DsrwYwService dsrwYwService;

  @Value("${app.dsrw.log-cleanup.enabled:true}")
  private boolean enabled;

  @Value("${app.dsrw.log-cleanup.retention-days:30}")
  private int retentionDays;

  @Value("${app.dsrw.log-cleanup.batch-size:500}")
  private int batchSize;

  @Value("${app.dsrw.log-cleanup.max-rounds:20}")
  private int maxRounds;

  public DsrwLogCleanupWorker(DsrwDao dsrwDao, DsrwYwService dsrwYwService) {
    this.dsrwDao = dsrwDao;
    this.dsrwYwService = dsrwYwService;
  }

  @Scheduled(fixedDelayString = "${app.dsrw.log-cleanup.interval-ms:3600000}")
  public void run() {
    execute(false);
  }

  public boolean runManual() {
    return runManualWithStats().executed();
  }

  public CleanupStats runManualWithStats() {
    return execute(true);
  }

  private CleanupStats execute(boolean manual) {
    if (!enabled && !manual) {
      return CleanupStats.disabled();
    }

    String lockVal = Thread.currentThread().getId() + "-" + System.currentTimeMillis();
    if (!dsrwYwService.tryLock(
      DsrwRedisConstants.LOG_CLEANUP_LOCK_KEY,
      lockVal,
      DsrwRedisConstants.LOG_CLEANUP_LOCK_TTL_SEC
    )) {
      return CleanupStats.locked();
    }

    int safeRetentionDays = Math.max(retentionDays, 7);
    int safeBatchSize = clamp(batchSize, 100, 5000);
    int safeMaxRounds = clamp(maxRounds, 1, 200);

    try {
      int deletedLogRows = 0;
      int deletedDetailRows = 0;
      int rounds = 0;

      for (int i = 0; i < safeMaxRounds; i++) {
        int details = dsrwDao.deleteExpiredLogDetails(safeRetentionDays, safeBatchSize);
        int logs = dsrwDao.deleteExpiredLogs(safeRetentionDays, safeBatchSize);
        if (details <= 0 && logs <= 0) {
          break;
        }
        deletedDetailRows += Math.max(details, 0);
        deletedLogRows += Math.max(logs, 0);
        rounds++;
      }

      int orphanRounds = Math.max(1, safeMaxRounds / 2);
      for (int i = 0; i < orphanRounds; i++) {
        int deleted = dsrwDao.deleteOrphanLogDetails(safeBatchSize);
        if (deleted <= 0) {
          break;
        }
        deletedDetailRows += deleted;
      }

      if (manual || deletedLogRows > 0 || deletedDetailRows > 0) {
        log.info(
          "dsrw log cleanup finished: retentionDays={}, batchSize={}, rounds={}, deletedLogs={}, deletedDetails={}",
          safeRetentionDays,
          safeBatchSize,
          rounds,
          deletedLogRows,
          deletedDetailRows
        );
      }
      return CleanupStats.executed(
        safeRetentionDays,
        safeBatchSize,
        rounds,
        deletedLogRows,
        deletedDetailRows
      );
    } catch (Exception ex) {
      log.warn("dsrw log cleanup failed: {}", ex.getMessage());
      return CleanupStats.failed(safeRetentionDays, safeBatchSize);
    } finally {
      dsrwYwService.unlock(DsrwRedisConstants.LOG_CLEANUP_LOCK_KEY, lockVal);
    }
  }

  private int clamp(int value, int min, int max) {
    if (value < min) {
      return min;
    }
    if (value > max) {
      return max;
    }
    return value;
  }

  public record CleanupStats(
    boolean executed,
    boolean skipped,
    String reason,
    int retentionDays,
    int batchSize,
    int rounds,
    int deletedLogs,
    int deletedDetails
  ) {
    private static CleanupStats disabled() {
      return new CleanupStats(false, true, "disabled", 0, 0, 0, 0, 0);
    }

    private static CleanupStats locked() {
      return new CleanupStats(false, true, "locked", 0, 0, 0, 0, 0);
    }

    private static CleanupStats failed(int retentionDays, int batchSize) {
      return new CleanupStats(false, false, "failed", retentionDays, batchSize, 0, 0, 0);
    }

    private static CleanupStats executed(
      int retentionDays,
      int batchSize,
      int rounds,
      int deletedLogs,
      int deletedDetails
    ) {
      return new CleanupStats(true, false, "ok", retentionDays, batchSize, rounds, deletedLogs, deletedDetails);
    }
  }
}
