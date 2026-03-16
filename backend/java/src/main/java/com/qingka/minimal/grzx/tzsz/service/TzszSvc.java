package com.qingka.minimal.grzx.tzsz.service;

import com.qingka.minimal.grzx.tzsz.dto.TzszSaveReq;
import com.qingka.minimal.grzx.tzsz.dto.TzszSettingsRes;
import com.qingka.minimal.grzx.tzsz.dto.TzszShowdocQrcodeRes;
import com.qingka.minimal.grzx.tzsz.dto.TzszShowdocScanReq;
import com.qingka.minimal.grzx.tzsz.dto.TzszShowdocScanRes;
import com.qingka.minimal.grzx.tzsz.dto.TzszTestReq;
import com.qingka.minimal.grzx.tzsz.dto.TzszTestRes;

public interface TzszSvc {
  TzszSettingsRes getSettings(Integer uid);

  void saveAll(Integer uid, TzszSaveReq request);

  TzszTestRes testNotify(Integer uid, TzszTestReq request);

  TzszShowdocQrcodeRes getShowdocQrcode();

  TzszShowdocScanRes checkShowdocScan(Integer uid, TzszShowdocScanReq request);
}
