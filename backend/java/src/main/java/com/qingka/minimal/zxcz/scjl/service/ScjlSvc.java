package com.qingka.minimal.zxcz.scjl.service;

import com.qingka.minimal.zxcz.scjl.dto.ScjlOrderReq;
import java.util.Map;

public interface ScjlSvc {
  Map<String, Object> list(Integer uid, Integer page, Integer size, String keyword, String status);

  Map<String, Object> stats(Integer uid);

  Map<String, Object> manualComplete(Integer uid, ScjlOrderReq req);

  Map<String, Object> retry(Integer uid, ScjlOrderReq req);
}
