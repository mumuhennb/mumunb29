package com.qingka.minimal.djbz.bzzx.service;

import com.qingka.minimal.common.PageData;
import com.qingka.minimal.djbz.bzzx.dto.BzzxLbReq;
import com.qingka.minimal.djbz.bzzx.dto.BzzxSgReq;
import com.qingka.minimal.djbz.bzzx.vo.BzzxItemVo;
import com.qingka.minimal.djbz.bzzx.vo.BzzxPgVo;
import java.util.List;

public interface BzzxSvc {
  BzzxPgVo<BzzxItemVo> list(Integer uid, BzzxLbReq req);

  BzzxItemVo detail(Integer uid, Integer id);

  Integer save(Integer uid, BzzxSgReq req, String clientIp);

  boolean remove(Integer uid, List<Integer> ids);

  PageData<BzzxItemVo> listLegacy(Integer uid, Integer page, Integer size, String type);

  Integer xz(Integer uid, BzzxSgReq req, String clientIp);

  boolean xg(Integer uid, Integer id, BzzxSgReq req);

  boolean px(Integer uid, Integer id, String type);

  boolean sc(Integer uid, List<Integer> ids);
}

