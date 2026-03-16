package com.qingka.minimal.xtgl.hdpz.hdpz.service;

import com.qingka.minimal.common.PageData;
import com.qingka.minimal.xtgl.hdpz.hdpz.dto.HdpzSaveReq;
import java.util.List;
import java.util.Map;

public interface HdpzSvc {
  PageData<Map<String, Object>> listActivities(
    Integer currentUid,
    int page,
    int size,
    String keyword,
    String type,
    Integer status
  );

  Integer saveActivity(Integer currentUid, HdpzSaveReq request);

  boolean deleteActivities(Integer currentUid, List<Integer> ids);

  PageData<Map<String, Object>> listReceiveLogs(
    Integer currentUid,
    int page,
    int size,
    Integer uid,
    Integer hid
  );

  boolean deleteReceiveLogs(Integer currentUid, List<Integer> ids);

  Map<String, Object> userSummary(Integer currentUid, int limit);

  PageData<Map<String, Object>> userList(Integer currentUid, int page, int size);

  boolean receiveReward(Integer currentUid, Integer hid);
}
