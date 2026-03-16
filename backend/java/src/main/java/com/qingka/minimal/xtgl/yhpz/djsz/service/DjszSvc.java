package com.qingka.minimal.xtgl.yhpz.djsz.service;

import com.qingka.minimal.common.PageData;
import com.qingka.minimal.xtgl.yhpz.djsz.dto.DjszSaveReq;
import com.qingka.minimal.xtgl.yhpz.djsz.dto.DjszUpdateReq;
import com.qingka.minimal.xtgl.yhpz.djsz.vo.DjszItemVo;

public interface DjszSvc {
  PageData<DjszItemVo> list(Integer uid, int page, int size, String keyword, Integer enabled);

  DjszItemVo detail(Integer uid, Integer id);

  Integer create(Integer uid, DjszSaveReq request);

  void update(Integer uid, Integer id, DjszUpdateReq request);

  void delete(Integer uid, Integer id);
}
