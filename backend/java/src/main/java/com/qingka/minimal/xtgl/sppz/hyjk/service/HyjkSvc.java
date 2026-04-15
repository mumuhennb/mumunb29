package com.qingka.minimal.xtgl.sppz.hyjk.service;

import java.util.List;
import java.util.Map;

public interface HyjkSvc {
  List<Map<String, Object>> getAllFenlei(Integer currentUid);

  Map<String, Object> getHuoyuanWithFenlei(Integer currentUid);

  Map<String, Object> getConfig(Integer currentUid);

  void saveConfig(Integer currentUid, Map<String, Object> payload);

  void saveBaseConfig(Integer currentUid, Map<String, Object> payload);

  void saveSourcesConfig(Integer currentUid, Map<String, Object> payload);

  void saveRulesConfig(Integer currentUid, Map<String, Object> payload);

  void clearAllConfig(Integer currentUid);

  Map<String, Object> getLogs(Integer currentUid, int page, int pageSize, String field, String kw);

  Map<String, Object> testShowdocPush(Integer currentUid, String url);

  Map<String, Object> getShowdocQrcode(Integer currentUid);

  Map<String, Object> getShowdocScanStatus(Integer currentUid, String qrscene);

  Map<String, Object> executePrefixReplace(Integer currentUid);

  Map<String, Object> previewPrefixReplaceImpact(Integer currentUid);

  Map<String, Object> applyAddPrefixPreview(Integer currentUid, String name, String fenleiId);
}

