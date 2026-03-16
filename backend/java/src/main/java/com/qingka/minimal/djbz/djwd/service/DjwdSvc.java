package com.qingka.minimal.djbz.djwd.service;

import com.qingka.minimal.djbz.djwd.dto.DjwdLbReq;
import com.qingka.minimal.djbz.djwd.dto.DjwdScReq;
import com.qingka.minimal.djbz.djwd.dto.DjwdSgReq;
import com.qingka.minimal.djbz.djwd.vo.DjwdCatVo;
import com.qingka.minimal.djbz.djwd.vo.DjwdDocVo;
import com.qingka.minimal.djbz.djwd.vo.DjwdExportVo;
import java.util.List;

public interface DjwdSvc {
  List<DjwdCatVo> categories(Integer uid);

  List<DjwdDocVo> list(Integer uid, DjwdLbReq req);

  DjwdDocVo detail(Integer uid, String code);

  DjwdExportVo export(Integer uid, String code);

  String save(Integer uid, DjwdSgReq req);

  boolean remove(Integer uid, DjwdScReq req);
}

