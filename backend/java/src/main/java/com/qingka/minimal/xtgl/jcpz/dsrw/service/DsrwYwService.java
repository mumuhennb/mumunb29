package com.qingka.minimal.xtgl.jcpz.dsrw.service;

import com.qingka.minimal.xtgl.jcpz.dsrw.dao.DsrwDao;
import com.qingka.minimal.xtgl.jcpz.dsrw.support.DsrwOrderChangeHelper;
import com.qingka.minimal.xtgl.jcpz.dsrw.support.redis.DsrwRedisConstants;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service("xtglJcpzDsrwYwService")
public class DsrwYwService {
  private static final Logger log = LoggerFactory.getLogger(DsrwYwService.class);
  private static final long REDIS_WARN_COOLDOWN_MS = 30_000L;

  private final DsrwDao dsrwDao;
  private final StringRedisTemplate redisTemplate;
  private volatile long lastRedisWarnTs = 0L;
  private volatile long redisUnavailableUntilTs = 0L;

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
    dsrwDao.ensureCoreConfigs(1);
    return dsrwDao.findConfigByRwbm(safeRwbm);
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
    try {
      String val = redisTemplate.opsForValue().get(lockKey);
      if (lockVal != null && lockVal.equals(val)) {
        redisTemplate.delete(lockKey);
      }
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
    Map<String, Integer> out = new LinkedHashMap<>();
    int tjdl = safeListLen(DsrwRedisConstants.TJDD_DUILIE_KEY);
    int tbdl =
      safeListLen(DsrwRedisConstants.JDTB_DUILIE_KEY) + safeListLen(DsrwRedisConstants.PLTB_DUILIE_KEY);
    int pldl = safeListLen(DsrwRedisConstants.PLBS_DUILIE_KEY);
    out.put("tjdl", tjdl);
    out.put("tbdl", tbdl);
    out.put("pldl", pldl);
    return out;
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
}
