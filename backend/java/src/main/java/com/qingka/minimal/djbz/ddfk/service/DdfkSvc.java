package com.qingka.minimal.djbz.ddfk.service;

import com.qingka.minimal.djbz.ddfk.dto.DdfkActionReq;
import com.qingka.minimal.djbz.ddfk.dto.DdfkCreateReq;
import com.qingka.minimal.djbz.ddfk.dto.DdfkIdReq;
import com.qingka.minimal.djbz.ddfk.dto.DdfkLbReq;
import com.qingka.minimal.djbz.ddfk.dto.DdfkMsgReq;
import com.qingka.minimal.djbz.ddfk.vo.DdfkDetailVo;
import com.qingka.minimal.djbz.ddfk.vo.DdfkPgVo;
import org.springframework.web.multipart.MultipartFile;

public interface DdfkSvc {
  DdfkPgVo list(Integer uid, DdfkLbReq req);

  DdfkDetailVo detail(Integer uid, Integer gid);

  Integer create(Integer uid, DdfkCreateReq req);

  Boolean send(Integer uid, DdfkMsgReq req);

  String uploadImage(Integer uid, Integer gid, MultipartFile file);

  Boolean markRead(Integer uid, DdfkIdReq req);

  Boolean finish(Integer uid, DdfkActionReq req);

  Boolean close(Integer uid, DdfkActionReq req);

  Boolean ignore(Integer uid, DdfkActionReq req);

  Boolean remove(Integer uid, DdfkIdReq req);
}
