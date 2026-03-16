package com.qingka.minimal.xtgl.sjtj.sjtj.service;

import java.util.Map;

public interface SjtjSvc {
  Map<String, Object> getOverview(Integer currentUserId, boolean forceRefreshAi, String requestApiKey);
}

