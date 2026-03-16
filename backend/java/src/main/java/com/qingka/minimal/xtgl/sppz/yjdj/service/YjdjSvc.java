package com.qingka.minimal.xtgl.sppz.yjdj.service;

import java.util.List;
import java.util.Map;

public interface YjdjSvc {
  List<Map<String, Object>> getHuoyuanList(Integer currentUid);

  List<Map<String, Object>> getFenleiList(Integer currentUid);

  Map<String, Object> getGoods(Integer currentUid, Integer hid, Integer interfaceType);

  Map<String, Object> refreshRemote(Integer currentUid, Integer hid, Integer interfaceType);

  Map<String, Object> createFenlei(Integer currentUid, String name);

  Map<String, Object> previewAddClass(
    Integer currentUid,
    Integer hid,
    Integer cateId,
    String addMode,
    Double addCode,
    Double addPlus,
    Integer interfaceType,
    List<String> cidList
  );

  Map<String, Object> addClass(
    Integer currentUid,
    Integer hid,
    Integer cateId,
    String addMode,
    Double addCode,
    Double addPlus,
    Integer interfaceType,
    List<String> cidList
  );

  Map<String, Object> updatePrice(
    Integer currentUid,
    Integer hid,
    String addMode,
    Double addCode,
    Double addPlus,
    Integer interfaceType
  );

  Map<String, Object> updateContent(Integer currentUid, Integer hid, Integer interfaceType);

  Map<String, Object> updateName(Integer currentUid, Integer hid, Integer interfaceType);

  Map<String, Object> checkBalance(Integer currentUid, Integer hid);

  Map<String, Object> replaceKeyword(Integer currentUid, Integer hid, String oldKeyword, String newKeyword);

  Map<String, Object> createTask(Integer currentUid, String action, Map<String, Object> payload);

  List<Map<String, Object>> listTasks(Integer currentUid, Integer limit);

  Map<String, Object> getTask(Integer currentUid, String taskId);

  Map<String, Object> retryTask(Integer currentUid, String taskId);
}

