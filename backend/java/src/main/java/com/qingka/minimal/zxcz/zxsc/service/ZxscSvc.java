package com.qingka.minimal.zxcz.zxsc.service;

import com.qingka.minimal.zxcz.zxsc.dto.ZxscSaveReq;
import com.qingka.minimal.zxcz.zxsc.dto.ZxscTestPayReq;
import com.qingka.minimal.zxcz.zxsc.dto.ZxscWithdrawReq;
import java.util.Map;

public interface ZxscSvc {
  Map<String, Object> getConfig(Integer uid);

  Map<String, Object> saveConfig(Integer uid, ZxscSaveReq req);

  Map<String, Object> refreshYqm(Integer uid);

  Map<String, Object> getStats(Integer uid);

  Map<String, Object> submitWithdraw(Integer uid, ZxscWithdrawReq req);

  Map<String, Object> testPay(Integer uid, ZxscTestPayReq req);
}
