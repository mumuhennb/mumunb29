package com.qingka.minimal.xtgl.tzpz.tdzh.service;

import com.qingka.minimal.common.PageData;
import java.util.List;
import java.util.Map;

public interface TdzhSvc {
  PageData<Map<String, Object>> listAccounts(Integer currentUid, int page, int size, String keyword, Integer status);

  Long saveAccount(Integer currentUid, Map<String, Object> payload);

  boolean deleteAccounts(Integer currentUid, List<Long> ids);

  Map<String, Object> testAccount(Integer currentUid, Map<String, Object> payload);

  PageData<Map<String, Object>> listTemplates(Integer currentUid, int page, int size, String keyword, Integer enabled);

  Long saveTemplate(Integer currentUid, Map<String, Object> payload);

  boolean deleteTemplates(Integer currentUid, List<Long> ids);

  Map<String, Object> testTemplate(Integer currentUid, Map<String, Object> payload);

  List<Map<String, Object>> listUsers(Integer currentUid, String keyword, int limit);

  Long createTask(Integer currentUid, Map<String, Object> payload);

  PageData<Map<String, Object>> listTasks(Integer currentUid, int page, int size, String keyword, String status);

  Map<String, Object> runTask(Integer currentUid, Long taskId);

  Map<String, Object> runPending(Integer currentUid, int limit);

  boolean cancelTask(Integer currentUid, Long taskId);

  Map<String, Object> retryFailedTask(Integer currentUid, Long taskId);

  PageData<Map<String, Object>> listLogs(
    Integer currentUid,
    int page,
    int size,
    Long rwId,
    Integer uid,
    String channel,
    String status,
    String keyword
  );

  List<Map<String, Object>> listChannelStats(Integer currentUid);
}
