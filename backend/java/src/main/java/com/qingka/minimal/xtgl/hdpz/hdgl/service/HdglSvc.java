package com.qingka.minimal.xtgl.hdpz.hdgl.service;

import com.qingka.minimal.common.PageData;
import java.util.List;
import java.util.Map;

public interface HdglSvc {
  PageData<Map<String, Object>> listLogs(Integer currentUid, int page, int size, Integer uid, Integer hid);

  boolean deleteLogs(Integer currentUid, List<Integer> ids);
}
