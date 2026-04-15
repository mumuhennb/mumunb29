package com.qingka.minimal.security;

import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

@Component
public class InMemoryRateLimiter {
  private static final int MAX_CACHE_SIZE = 20_000;
  private final ConcurrentHashMap<String, Counter> counters = new ConcurrentHashMap<>();

  public boolean tryAcquire(String key, int limit, int windowSeconds) {
    if (limit <= 0 || windowSeconds <= 0) {
      return true;
    }
    long now = System.currentTimeMillis();
    long windowMs = windowSeconds * 1000L;
    Counter counter = counters.computeIfAbsent(key, k -> new Counter(now + windowMs));
    boolean allowed = counter.tryAcquire(now, windowMs, limit);
    if (counters.size() > MAX_CACHE_SIZE) {
      cleanup(now);
    }
    return allowed;
  }

  private void cleanup(long now) {
    int target = MAX_CACHE_SIZE / 2;
    Iterator<Map.Entry<String, Counter>> it = counters.entrySet().iterator();
    while (it.hasNext() && counters.size() > target) {
      Map.Entry<String, Counter> entry = it.next();
      if (entry.getValue().isExpired(now)) {
        it.remove();
      }
    }
  }

  private static final class Counter {
    private long expireAt;
    private int count;

    private Counter(long expireAt) {
      this.expireAt = expireAt;
    }

    private synchronized boolean tryAcquire(long now, long windowMs, int limit) {
      if (now >= expireAt) {
        expireAt = now + windowMs;
        count = 0;
      }
      if (count >= limit) {
        return false;
      }
      count++;
      return true;
    }

    private synchronized boolean isExpired(long now) {
      return now >= expireAt;
    }
  }
}
