package com.qingka.minimal.xtgl.sjtj.xhz.service;

import java.util.Map;

public interface XhzSvc {
  Map<String, Object> getOverview(Integer currentUserId, boolean forceRefreshAi, String requestApiKey);
}
