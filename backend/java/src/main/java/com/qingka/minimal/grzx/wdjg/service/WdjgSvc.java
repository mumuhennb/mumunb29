package com.qingka.minimal.grzx.wdjg.service;

import java.util.List;
import java.util.Map;

public interface WdjgSvc {
  Map<String, Object> list(Integer uid, Map<String, Object> payload);

  List<Map<String, Object>> fenleiOptions(Integer uid);
}
