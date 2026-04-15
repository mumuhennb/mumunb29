package com.qingka.minimal.xtgl.sppz.hypz.service;

import com.qingka.minimal.common.PageData;
import com.qingka.minimal.xtgl.sppz.hypz.vo.HypzMetaVo;
import java.util.List;
import java.util.Map;

public interface HypzSvc {
  HypzMetaVo meta(Integer currentUid);

  PageData<Map<String, Object>> list(
    Integer currentUid,
    int page,
    int size,
    String keyword,
    String pt,
    String bizCategory,
    String status
  );

  Integer create(Integer currentUid, Map<String, Object> payload);

  boolean update(Integer currentUid, Integer hid, Map<String, Object> payload);

  Map<String, Object> syncBalance(Integer currentUid, List<Integer> ids);

  boolean deleteBatch(Integer currentUid, List<Integer> ids);

  boolean deleteOne(Integer currentUid, Integer hid);

  List<Map<String, Object>> listYylwServiceConfigs(Integer currentUid);

  boolean saveYylwServiceConfig(Integer currentUid, Map<String, Object> payload);

  boolean deleteYylwServiceConfig(Integer currentUid, String serviceKey);

  Map<String, Object> initYylwServiceConfigs(Integer currentUid);

  List<Map<String, Object>> listZwlwServiceConfigs(Integer currentUid);

  boolean saveZwlwServiceConfig(Integer currentUid, Map<String, Object> payload);

  boolean deleteZwlwServiceConfig(Integer currentUid, String serviceKey);

  Map<String, Object> initZwlwServiceConfigs(Integer currentUid);

  List<Map<String, Object>> listAdzsServiceConfigs(Integer currentUid);

  boolean saveAdzsServiceConfig(Integer currentUid, Map<String, Object> payload);

  boolean deleteAdzsServiceConfig(Integer currentUid, String serviceKey);

  Map<String, Object> initAdzsServiceConfigs(Integer currentUid);
}
