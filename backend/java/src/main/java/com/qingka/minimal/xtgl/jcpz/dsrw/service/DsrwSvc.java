package com.qingka.minimal.xtgl.jcpz.dsrw.service;

import com.qingka.minimal.common.PageData;
import java.util.List;
import java.util.Map;

public interface DsrwSvc {
  List<Map<String, Object>> listRwPz(Integer uid, String keyword, String rwlx, Integer sfkq);

  boolean updateRwPzSfkq(Integer uid, String rwbm, Integer sfkq);

  Long createRwPz(Integer uid, Map<String, Object> payload);

  boolean updateRwPz(Integer uid, Long id, Map<String, Object> payload);

  boolean deleteRwPz(Integer uid, List<Long> ids);

  boolean sortRwPz(Integer uid, Long id, String type);

  List<Map<String, Object>> exportRwPz(Integer uid, String keyword, String rwlx, Integer sfkq);

  Map<String, Object> importRwPz(Integer uid, List<Map<String, Object>> rows);

  boolean runTask(Integer uid, String rwbm);

  Map<String, Object> runLogCleanup(Integer uid);

  Map<String, Object> getDlzt(Integer uid);

  PageData<Map<String, Object>> pageRwRz(
    Integer uid,
    Integer page,
    Integer size,
    String rwbm,
    String rwlx,
    String zt,
    String kssj,
    String jssj
  );

  Map<String, Object> getRwRzmx(
    Integer uid,
    Long rzid,
    String mxzt,
    Integer showChanged,
    Integer page,
    Integer size
  );
}
