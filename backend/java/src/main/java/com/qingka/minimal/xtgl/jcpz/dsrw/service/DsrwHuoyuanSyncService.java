package com.qingka.minimal.xtgl.jcpz.dsrw.service;

import java.util.List;
import java.util.Map;

public interface DsrwHuoyuanSyncService {
  Map<String, Object> syncByConfig(Integer currentUid, List<Integer> ids);

  Map<String, Object> syncByConfigAsSystem(List<Integer> ids);
}
