package com.qingka.minimal.sxdk.taishan.service;

import com.qingka.minimal.common.PageData;
import java.util.Map;

public interface TaishanSvc {
  PageData<Map<String, Object>> list(Integer uid, int page, int size, String keyword, String searchField);

  Map<String, Object> detail(Integer uid, Integer id);

  Map<String, Object> balance(Integer uid);

  Map<String, Object> price(Integer uid, String platform, Integer days, Integer runType);

  Map<String, Object> add(Integer uid, Map<String, Object> payload);

  Map<String, Object> edit(Integer uid, Integer id, Map<String, Object> payload);

  Map<String, Object> del(Integer uid, Integer id);

  Map<String, Object> getLog(Integer uid, Integer id);

  Map<String, Object> getNotice(Integer uid);

  Map<String, Object> querySourceOrder(Integer uid, Integer id);

  Map<String, Object> searchPhoneInfo(Integer uid, Map<String, Object> payload);

  Map<String, Object> nowCheck(Integer uid, Integer id, String platform);

  Map<String, Object> buPapers(Integer uid, Integer id, String startTime, String endTime, String levelName);

  Map<String, Object> changeCheckCode(Integer uid, Integer id, Integer code);

  Map<String, Object> changeHolidayCode(Integer uid, Integer id, Integer code);

  Map<String, Object> useShowDoc(Integer uid, Integer id, String showDocUrl);

  Map<String, Object> getCommentList(Integer uid, Integer id);

  Map<String, Object> addComment(Integer uid, Integer id, String question);

  Map<String, Object> getAsyncTask(Integer uid, Integer id);

  Map<String, Object> xybBindWx(Integer uid, Integer id);

  Map<String, Object> getWxPush(Integer uid, Integer id);

  Map<String, Object> xxyGetSchoolList(Integer uid);

  Map<String, Object> xxtGetSchoolList(Integer uid, String filter);

  Map<String, Object> hzjGetSchoolList(Integer uid);

  Map<String, Object> xxyAddressSearchPoi(Integer uid, Map<String, Object> payload);

  Map<String, Object> syncOrders(Integer uid);
}
