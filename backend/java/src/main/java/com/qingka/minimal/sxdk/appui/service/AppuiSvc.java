package com.qingka.minimal.sxdk.appui.service;

import com.qingka.minimal.common.PageData;
import java.util.Map;

public interface AppuiSvc {
  PageData<Map<String, Object>> list(Integer uid, int page, int size, String cid, String user, String address);

  Map<String, Object> detail(Integer uid, Integer id);

  Map<String, Object> balance(Integer uid);

  Map<String, Object> getClassList(Integer uid);

  Map<String, Object> getSchoolList(Integer uid, String pid);

  Map<String, Object> queryAccount(Integer uid, Map<String, Object> payload);

  Map<String, Object> add(Integer uid, Map<String, Object> payload);

  Map<String, Object> edit(Integer uid, Integer id, Map<String, Object> payload);

  Map<String, Object> getLog(Integer uid, Integer id, String yid);

  Map<String, Object> resetLog(Integer uid, Map<String, Object> payload);

  Map<String, Object> addDays(Integer uid, Integer id, Integer days);
}
