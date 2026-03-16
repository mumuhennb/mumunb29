package com.qingka.minimal.xtgl.sppz.wkkg.service;

import java.util.List;
import java.util.Map;

public interface WkkgSvc {
  Map<String, Object> list(
    Integer currentUid,
    int page,
    int size,
    String keyword,
    Integer fenlei,
    Integer docking,
    Integer status
  );

  List<Map<String, Object>> fenleiOptions(Integer currentUid);

  List<Map<String, Object>> huoyuanOptions(Integer currentUid);

  void updateOne(Integer currentUid, Integer cid, Map<String, Object> updates);

  void batchUpdate(Integer currentUid, List<Integer> cids, Map<String, Object> updates);
}

