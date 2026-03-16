package com.qingka.minimal.ybp.gzt.service;

import com.qingka.minimal.ybp.gzt.dto.HdReq;
import com.qingka.minimal.ybp.gzt.dto.RzReq;
import com.qingka.minimal.ybp.gzt.vo.HdVo;
import com.qingka.minimal.ybp.gzt.vo.QdVo;
import com.qingka.minimal.ybp.gzt.vo.RzVo;
import com.qingka.minimal.ybp.gzt.vo.ZbVo;

import java.util.List;

public interface GztSvc {
    ZbVo zb(Integer uid);

    List<RzVo> rz(Integer uid, RzReq req);

    List<HdVo> hd(Integer uid, HdReq req);

    QdVo qd(Integer uid);
}
