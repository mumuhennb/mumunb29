package com.qingka.minimal.grzx.zysq.service;

import java.util.Map;

public interface ZysqSvc {
  Map<String, Object> listPlans(Integer uid, int page, int limit, boolean needPage, Integer status, String keyword);

  Map<String, Object> listRecords(
    Integer uid,
    int page,
    int limit,
    Integer categoryId,
    Integer status,
    String startTime,
    String endTime
  );

  Map<String, Object> apply(Integer uid, Integer configId);

  Map<String, Object> redeem(Integer uid, Integer recordId);
}
