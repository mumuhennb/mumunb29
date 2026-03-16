package com.qingka.minimal.xtgl.zypz.zygl.service;

import com.qingka.minimal.common.PageData;
import com.qingka.minimal.xtgl.zypz.zygl.dto.ZyglConfigSaveReq;
import java.util.List;
import java.util.Map;

public interface ZyglSvc {
  PageData<Map<String, Object>> listConfigs(Integer currentUid, int page, int size, String keyword, Integer status);

  Map<String, Object> listCategories(Integer currentUid);

  Integer saveConfig(Integer currentUid, ZyglConfigSaveReq request);

  boolean deleteConfigs(Integer currentUid, List<Integer> ids);

  boolean updateConfigStatus(Integer currentUid, Integer id, Integer status);

  Map<String, Object> listConfigUsers(Integer currentUid, Integer configId);

  PageData<Map<String, Object>> listRecords(
    Integer currentUid,
    int page,
    int size,
    Integer uid,
    Integer categoryId,
    Integer status
  );

  boolean cancelRecord(Integer currentUid, Integer recordId);
}



