package com.qingka.minimal.xtgl.sppz.spsz.service;

import java.util.List;
import java.util.Map;

public interface SpszSvc {
  List<Map<String, Object>> getFenleiOptions(Integer currentUid);

  List<Map<String, Object>> getHuoyuanOptions(Integer currentUid);

  Map<String, Object> classList(Integer currentUid, Map<String, Object> payload);

  void deleteClass(Integer currentUid, Integer cid);

  void batchDeleteClass(Integer currentUid, List<Integer> cids);

  void batchUpdateStatus(Integer currentUid, List<Integer> cids, Integer status);

  void batchUpdatePriceSort(Integer currentUid, List<Map<String, Object>> updates);

  void upclass(Integer currentUid, Map<String, Object> payload);

  Map<String, Object> upclassPl(Integer currentUid, Map<String, Object> payload);

  Map<String, Object> batchAddSecretPrice(Integer currentUid, Map<String, Object> payload);

  Map<String, Object> keywordUpdate(Integer currentUid, Map<String, Object> payload);

  Map<String, Object> smartSort(Integer currentUid, Map<String, Object> payload);
}
