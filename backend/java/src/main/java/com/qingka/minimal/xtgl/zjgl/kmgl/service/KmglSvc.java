package com.qingka.minimal.xtgl.zjgl.kmgl.service;

import com.qingka.minimal.common.PageData;
import com.qingka.minimal.xtgl.zjgl.kmgl.dto.KmglCreateReq;
import com.qingka.minimal.xtgl.zjgl.kmgl.dto.KmglUpdateReq;
import java.util.List;
import java.util.Map;

public interface KmglSvc {
  PageData<Map<String, Object>> list(Integer uid, int page, int size);

  Integer create(Integer uid, KmglCreateReq request);

  void update(Integer uid, Integer id, KmglUpdateReq request);

  void markUsed(Integer uid, Integer id);

  void deleteBatch(Integer uid, List<Integer> ids);
}
