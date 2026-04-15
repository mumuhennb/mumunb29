package com.qingka.minimal.sxdk.baitan.service;

import com.qingka.minimal.common.PageData;
import java.util.Map;

public interface BaitanSvc {
  PageData<Map<String, Object>> list(Integer uid, int page, int size, String keyword, String searchField);

  Map<String, Object> add(Integer uid, Map<String, Object> payload);

  Map<String, Object> edit(Integer uid, Integer id, Map<String, Object> payload);

  Map<String, Object> del(Integer uid, Integer id);

  Map<String, Object> sendAddDay(Integer uid, Integer id, Integer days);

  Map<String, Object> getLog(Integer uid, Integer id);

  Map<String, Object> getNotice(Integer uid);

  Map<String, Object> querySourceOrder(Integer uid, Integer id);

  Map<String, Object> searchPhoneInfo(Integer uid, Map<String, Object> payload);

  Map<String, Object> detail(Integer uid, Integer id);

  Map<String, Object> balance(Integer uid);

  Map<String, Object> price(Integer uid, String type, Integer days);
}
