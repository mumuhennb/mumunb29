package com.qingka.minimal.xtgl.zjgl.txsh.service;

import com.qingka.minimal.xtgl.zjgl.txsh.dto.TxshProcessReq;
import java.util.Map;

public interface TxshSvc {
  Map<String, Object> list(Integer uid, int page, int size, Integer qUid, Integer status, String type, String keyword);

  Map<String, Object> stats(Integer uid);

  Map<String, Object> process(Integer uid, TxshProcessReq request);
}
