package com.qingka.minimal.xtgl.jcpz.bzpz.service;

import com.qingka.minimal.common.PageData;
import com.qingka.minimal.xtgl.jcpz.bzpz.dto.BzpzLbReq;
import com.qingka.minimal.xtgl.jcpz.bzpz.dto.BzpzSgReq;
import com.qingka.minimal.xtgl.jcpz.bzpz.vo.BzpzItemVo;
import com.qingka.minimal.xtgl.jcpz.bzpz.vo.BzpzPgVo;
import java.util.List;

public interface BzpzSvc {
  BzpzPgVo<BzpzItemVo> lb(Integer uid, BzpzLbReq req);

  PageData<BzpzItemVo> listLegacy(Integer uid, Integer page, Integer size, String type);

  Integer xz(Integer uid, BzpzSgReq req, String clientIp);

  boolean xg(Integer uid, Integer id, BzpzSgReq req);

  boolean px(Integer uid, Integer id, String type);

  boolean sc(Integer uid, List<Integer> ids);
}
