package com.qingka.minimal.xtgl.jcpz.dsrw.service;

import com.qingka.minimal.xtgl.jcpz.dsrw.dao.DsrwDao;
import com.qingka.minimal.xtgl.jcpz.dsrw.support.DsrwOrderChangeHelper;
import com.qingka.minimal.xtgl.jcpz.dsrw.support.redis.DsrwRedisConstants;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

@Service("xtglJcpzDsrwYwService")
public class DsrwYwService {
  private static final Logger log = LoggerFactory.getLogger(DsrwYwService.class);
  private static final long REDIS_WARN_COOLDOWN_MS = 30_000L;
  private static final long RW_PZ_CACHE_TTL_MS = 5_000L;
  private static final long DLZT_CACHE_TTL_MS = 1_000L;
  private static final DefaultRedisScript<Long> UNLOCK_IF_MATCH_SCRIPT = buildUnlockScript();
  private static final DefaultRedisScript<Long> DRAIN_DELAY_QUEUE_SCRIPT = buildDrainDelayQueueScript();
  private static final DefaultRedisScript<List> POP_QUEUE_BATCH_SCRIPT = buildPopQueueBatchScript();

  private final DsrwDao dsrwDao;
  private final StringRedisTemplate redisTemplate;
  private final Map<String, CachedRwPz> rwPzCache = new ConcurrentHashMap<>();
  private volatile long lastRedisWarnTs = 0L;
  private volatile long redisUnavailableUntilTs = 0L;
  private volatile QueueSnapshot dlztSnapshot = new QueueSnapshot(0, 0, 0, 0L);

  public DsrwYwService(
    @Qualifier("xtglJcpzDsrwDao") DsrwDao dsrwDao,
    StringRedisTemplate redisTemplate
  ) {
    this.dsrwDao = dsrwDao;
    this.redisTemplate = redisTemplate;
  }

  public void ensureCoreRwPz(Integer uid) {
    dsrwDao.ensureCoreConfigs(uid);
  }

  public Map<String, Object> getRwPz(String rwbm) {
    String safeRwbm = trimToNull(rwbm);
    if (safeRwbm == null) {
      return null;
    }
    long now = System.currentTimeMillis();
    CachedRwPz cached = rwPzCache.get(safeRwbm);
    if (cached != null && cached.expireAtMs > now) {
      return cached.data;
    }
    dsrwDao.ensureCoreConfigs(1);
    Map<String, Object> loaded = dsrwDao.findConfigByRwbm(safeRwbm);
    if (loaded == null) {
      rwPzCache.remove(safeRwbm);
      return null;
    }
    Map<String, Object> stable = new LinkedHashMap<>(loaded);
    rwPzCache.put(safeRwbm, new CachedRwPz(stable, now + RW_PZ_CACHE_TTL_MS));
    return stable;
  }

  public boolean isRwEnabled(String rwbm) {
    Map<String, Object> pz = getRwPz(rwbm);
    if (pz == null) {
      return false;
    }
    return toInt(pz.get("sfkq"), 0) == 1;
  }

  public int getZxzq(String rwbm, int fallback) {
    Map<String, Object> pz = getRwPz(rwbm);
    int v = toInt(pz == null ? null : pz.get("zxzq"), fallback);
    return v <= 0 ? fallback : v;
  }

  public int getPlsl(String rwbm, int fallback) {
    Map<String, Object> pz = getRwPz(rwbm);
    int v = toInt(pz == null ? null : pz.get("plsl"), fallback);
    return v <= 0 ? fallback : v;
  }

  public int getZdcs(String rwbm, int fallback) {
    Map<String, Object> pz = getRwPz(rwbm);
    int v = toInt(pz == null ? null : pz.get("zdcs"), fallback);
    return v <= 0 ? fallback : v;
  }

  public int getQueueRefillTrigger(String rwbm, int fallback) {
    int trigger = fallback > 0 ? fallback : DsrwRedisConstants.QUEUE_REFILL_TRIGGER_DEFAULT;
    Map<String, Object> pz = getRwPz(rwbm);
    if (pz != null) {
      int plsl = toInt(pz.get("plsl"), trigger);
      if (plsl > 0) {
        trigger = Math.max(trigger, plsl);
      }
    }
    trigger = Math.max(trigger, DsrwRedisConstants.QUEUE_REFILL_TRIGGER_FLOOR);
    if (trigger >= DsrwRedisConstants.QUEUE_TARGET_SIZE) {
      trigger = Math.max(
        DsrwRedisConstants.QUEUE_REFILL_TRIGGER_FLOOR,
        DsrwRedisConstants.QUEUE_TARGET_SIZE / 2
      );
    }
    return trigger;
  }

  public int drainDueDelayQueue(String delayKey, String queueKey, String dedupeSetKey, int batch) {
    if (shouldSkipRedisOps()) {
      return 0;
    }
    try {
      long now = System.currentTimeMillis() / 1000L;
      Long moved = redisTemplate.execute(
        DRAIN_DELAY_QUEUE_SCRIPT,
        List.of(delayKey, queueKey, dedupeSetKey),
        String.valueOf(now),
        String.valueOf(Math.max(1, batch))
      );
      return moved == null ? 0 : Math.max(0, moved.intValue());
    } catch (Exception ex) {
      logRedisUnavailable("drainDueDelayQueue(" + delayKey + ")", ex);
      return 0;
    }
  }

  public List<String> popQueueBatch(String queueKey, int batch) {
    if (shouldSkipRedisOps()) {
      return List.of();
    }
    int safeBatch = Math.max(1, batch);
    try {
      List<?> popped = redisTemplate.execute(
        POP_QUEUE_BATCH_SCRIPT,
        List.of(queueKey),
        String.valueOf(safeBatch)
      );
      if (popped == null || popped.isEmpty()) {
        return List.of();
      }
      List<String> out = new ArrayList<>(popped.size());
      for (Object item : popped) {
        if (item == null) {
          continue;
        }
        String text = String.valueOf(item).trim();
        if (!text.isEmpty()) {
          out.add(text);
        }
      }
      return out;
    } catch (Exception ex) {
      logRedisUnavailable("popQueueBatch(" + queueKey + ")", ex);
      return List.of();
    }
  }

  public void invalidateRwPzCache(String rwbm) {
    String safeRwbm = trimToNull(rwbm);
    if (safeRwbm == null) {
      return;
    }
    rwPzCache.remove(safeRwbm);
  }

  public void invalidateAllRwPzCache() {
    rwPzCache.clear();
  }

  public boolean hasHuoyuanOrderSyncColumn() {
    return dsrwDao.hasHuoyuanOrderSyncColumn();
  }

  public boolean isOrderHuoyuanSyncEnabled(Integer oid) {
    return dsrwDao.isOrderHuoyuanSyncEnabled(oid);
  }

  public boolean tryLock(String lockKey, String lockVal, long ttlSec) {
    if (shouldSkipRedisOps()) {
      return false;
    }
    try {
      Boolean got = redisTemplate.opsForValue().setIfAbsent(lockKey, lockVal, Duration.ofSeconds(ttlSec));
      return Boolean.TRUE.equals(got);
    } catch (Exception ex) {
      logRedisUnavailable("tryLock(" + lockKey + ")", ex);
      return false;
    }
  }

  public void unlock(String lockKey, String lockVal) {
    if (shouldSkipRedisOps()) {
      return;
    }
    if (lockVal == null || lockVal.isBlank()) {
      return;
    }
    try {
      redisTemplate.execute(UNLOCK_IF_MATCH_SCRIPT, List.of(lockKey), lockVal);
    } catch (Exception ex) {
      logRedisUnavailable("unlock(" + lockKey + ")", ex);
    }
  }

  public long createRz(String rwbm, String rwmc, String rwlx, String cflx) {
    Map<String, Integer> dlzt = getDlzt();
    return dsrwDao.createRunLog(
      rwbm,
      rwmc,
      rwlx,
      cflx == null ? "auto" : cflx,
      dlzt.get("tjdl"),
      dlzt.get("tbdl"),
      dlzt.get("pldl")
    );
  }

  public void finishRz(long rzid, String zt, int clsl, int cgsl, int sbsl, long hsms, String zxxx) {
    if (rzid <= 0) {
      return;
    }
    Map<String, Integer> dlzt = getDlzt();
    dsrwDao.finishRunLog(
      rzid,
      zt,
      clsl,
      cgsl,
      sbsl,
      Math.max(hsms, 0L),
      zxxx == null ? "" : zxxx,
      dlzt.get("tjdl"),
      dlzt.get("tbdl"),
      dlzt.get("pldl")
    );
  }

  public void addRzmx(long rzid, String rwbm, Integer ddid, String mxzt, String mxlx, String nr, String xqjson) {
    if (rzid <= 0) {
      return;
    }
    Map<String, Object> parsed = DsrwOrderChangeHelper.parse(xqjson, nr);
    int showStatus = DsrwOrderChangeHelper.normalizeShowFlag(parsed.get("showFlag"), nr);
    String orderStatus = DsrwOrderChangeHelper.normalizeAfter(parsed.get("statusAfter"));
    String orderProcess = DsrwOrderChangeHelper.normalizeAfter(parsed.get("processAfter"));
    String orderRemarks = DsrwOrderChangeHelper.normalizeAfter(parsed.get("remarksAfter"));
    dsrwDao.addRunLogDetail(
      rzid,
      rwbm,
      ddid,
      mxzt == null ? "success" : mxzt,
      mxlx == null ? "other" : mxlx,
      nr == null ? "" : nr,
      showStatus,
      orderStatus,
      orderProcess,
      orderRemarks,
      xqjson
    );
  }

  public Map<String, Integer> getDlzt() {
    long now = System.currentTimeMillis();
    QueueSnapshot cached = dlztSnapshot;
    if (cached.expireAtMs > now) {
      return cached.toMap();
    }
    int tjdl = safeListLen(DsrwRedisConstants.TJDD_DUILIE_KEY);
    int tbdl =
      safeListLen(DsrwRedisConstants.JDTB_DUILIE_KEY) + safeListLen(DsrwRedisConstants.PLTB_DUILIE_KEY);
    int pldl = safeListLen(DsrwRedisConstants.PLBS_DUILIE_KEY);
    QueueSnapshot fresh = new QueueSnapshot(tjdl, tbdl, pldl, now + DLZT_CACHE_TTL_MS);
    dlztSnapshot = fresh;
    return fresh.toMap();
  }

  private int safeListLen(String key) {
    if (shouldSkipRedisOps()) {
      return 0;
    }
    try {
      Long len = redisTemplate.opsForList().size(key);
      return len == null ? 0 : len.intValue();
    } catch (Exception ex) {
      logRedisUnavailable("listSize(" + key + ")", ex);
      return 0;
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

  private String trimToNull(String value) {
    if (value == null) {
      return null;
    }
    String t = value.trim();
    return t.isEmpty() ? null : t;
  }

  private int toInt(Object raw, int fallback) {
    if (raw == null) {
      return fallback;
    }
    if (raw instanceof Boolean bool) {
      return bool ? 1 : 0;
    }
    if (raw instanceof Number number) {
      return number.intValue();
    }
    try {
      String text = String.valueOf(raw).trim();
      if (text.isEmpty()) {
        return fallback;
      }
      if ("true".equalsIgnoreCase(text)) {
        return 1;
      }
      if ("false".equalsIgnoreCase(text)) {
        return 0;
      }
      return Integer.parseInt(text);
    } catch (Exception ignore) {
      return fallback;
    }
  }

  private static DefaultRedisScript<Long> buildUnlockScript() {
    DefaultRedisScript<Long> script = new DefaultRedisScript<>();
    script.setResultType(Long.class);
    script.setScriptText(
      """
      if redis.call('get', KEYS[1]) == ARGV[1] then
        return redis.call('del', KEYS[1])
      end
      return 0
      """
    );
    return script;
  }

  private static DefaultRedisScript<Long> buildDrainDelayQueueScript() {
    DefaultRedisScript<Long> script = new DefaultRedisScript<>();
    script.setResultType(Long.class);
    script.setScriptText(
      """
      local values = redis.call('ZRANGEBYSCORE', KEYS[1], '-inf', ARGV[1], 'LIMIT', 0, ARGV[2])
      local moved = 0
      for i = 1, #values do
        local v = values[i]
        if redis.call('ZREM', KEYS[1], v) > 0 then
          redis.call('LPUSH', KEYS[2], v)
          redis.call('SADD', KEYS[3], v)
          moved = moved + 1
        end
      end
      return moved
      """
    );
    return script;
  }

  private static DefaultRedisScript<List> buildPopQueueBatchScript() {
    DefaultRedisScript<List> script = new DefaultRedisScript<>();
    script.setResultType(List.class);
    script.setScriptText(
      """
      local batch = tonumber(ARGV[1]) or 1
      if batch < 1 then
        batch = 1
      end
      local out = {}
      for i = 1, batch do
        local v = redis.call('RPOP', KEYS[1])
        if not v then
          break
        end
        table.insert(out, v)
      end
      return out
      """
    );
    return script;
  }

  private record CachedRwPz(Map<String, Object> data, long expireAtMs) {}

  private record QueueSnapshot(int tjdl, int tbdl, int pldl, long expireAtMs) {
    Map<String, Integer> toMap() {
      Map<String, Integer> out = new LinkedHashMap<>();
      out.put("tjdl", tjdl);
      out.put("tbdl", tbdl);
      out.put("pldl", pldl);
      return out;
    }
  }
}
