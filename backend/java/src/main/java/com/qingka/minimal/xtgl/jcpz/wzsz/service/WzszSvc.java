package com.qingka.minimal.xtgl.jcpz.wzsz.service;

import java.util.Map;

public interface WzszSvc {
  Map<String, String> getSettings(Integer currentUid);

  void saveSettings(Integer currentUid, Map<String, Object> payload);
}
