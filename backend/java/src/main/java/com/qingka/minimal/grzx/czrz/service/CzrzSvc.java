package com.qingka.minimal.grzx.czrz.service;

import com.qingka.minimal.grzx.czrz.dto.CzrzClearReq;
import com.qingka.minimal.grzx.czrz.dto.CzrzExportReq;
import com.qingka.minimal.grzx.czrz.dto.CzrzListReq;
import com.qingka.minimal.grzx.czrz.vo.CzrzItemVo;
import com.qingka.minimal.grzx.czrz.vo.CzrzPageVo;
import java.util.List;

public interface CzrzSvc {
  CzrzPageVo list(Integer currentUid, CzrzListReq request);

  CzrzItemVo detail(Integer currentUid, Integer id);

  List<String> listTypes(Integer currentUid);

  int clear(Integer currentUid, CzrzClearReq request);

  CzrzPageVo export(Integer currentUid, CzrzExportReq request);
}
