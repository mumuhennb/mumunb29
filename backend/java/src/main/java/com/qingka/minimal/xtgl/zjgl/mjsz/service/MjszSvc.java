package com.qingka.minimal.xtgl.zjgl.mjsz.service;

import com.qingka.minimal.common.PageData;
import com.qingka.minimal.xtgl.zjgl.mjsz.dto.MjszCreateReq;
import com.qingka.minimal.xtgl.zjgl.mjsz.dto.MjszUpdateReq;
import java.util.List;
import java.util.Map;

public interface MjszSvc {
  PageData<Map<String, Object>> list(Integer uid, int page, int size, String uidKeyword);

  Map<String, Object> options(Integer uid);

  Integer create(Integer uid, MjszCreateReq request);

  void update(Integer uid, Integer mid, MjszUpdateReq request);

  void deleteBatch(Integer uid, List<Integer> ids);
}
