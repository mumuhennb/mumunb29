package com.qingka.minimal.ybp.ssgg.service;

import com.qingka.minimal.ybp.ssgg.dto.LbReq;
import com.qingka.minimal.ybp.ssgg.dto.SgReq;
import com.qingka.minimal.ybp.ssgg.vo.PgVo;
import com.qingka.minimal.ybp.ssgg.vo.SgVo;

import java.util.List;

public interface SsggSvc {
    List<SgVo> lt(Integer uid, int limit);

    PgVo<SgVo> lb(Integer uid, LbReq req);

    Integer xz(Integer uid, SgReq req);

    boolean xg(Integer uid, Integer id, SgReq req);

    boolean px(Integer uid, Integer id, String type);

    boolean sc(Integer uid, List<Integer> ids);
}
