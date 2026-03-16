package com.qingka.minimal.zxcz.spfl.service;

import com.qingka.minimal.zxcz.spfl.dto.SpflBatchIncreaseReq;
import com.qingka.minimal.zxcz.spfl.dto.SpflBatchStatusReq;
import com.qingka.minimal.zxcz.spfl.dto.SpflRestoreReq;
import com.qingka.minimal.zxcz.spfl.dto.SpflSaveReq;
import java.util.Map;

public interface SpflSvc {
  Map<String, Object> categories(Integer uid);

  Map<String, Object> list(Integer uid, Integer page, Integer size, String keyword, String fenlei, Integer status);

  Map<String, Object> saveItem(Integer uid, SpflSaveReq req);

  Map<String, Object> batchStatus(Integer uid, SpflBatchStatusReq req);

  Map<String, Object> batchIncrease(Integer uid, SpflBatchIncreaseReq req);

  Map<String, Object> restoreDefault(Integer uid, SpflRestoreReq req);
}
