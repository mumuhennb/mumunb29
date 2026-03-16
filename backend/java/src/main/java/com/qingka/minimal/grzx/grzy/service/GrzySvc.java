package com.qingka.minimal.grzx.grzy.service;

import com.qingka.minimal.grzx.grzy.dto.GrzyInviteCodeRes;
import com.qingka.minimal.grzx.grzy.dto.GrzyKeyActionRes;
import com.qingka.minimal.grzx.grzy.dto.GrzyParentMigrateReq;
import com.qingka.minimal.grzx.grzy.dto.GrzyPasswordUpdateReq;
import com.qingka.minimal.grzx.grzy.dto.GrzyProfileUpdateReq;

import java.util.Map;

public interface GrzySvc {
  Map<String, Object> info(Integer uid);

  void updateProfile(Integer uid, GrzyProfileUpdateReq req);

  void updatePassword(Integer uid, GrzyPasswordUpdateReq req);

  Map<String, Object> migrateParent(Integer uid, GrzyParentMigrateReq req);

  GrzyKeyActionRes openApiKey(Integer uid);

  GrzyKeyActionRes refreshApiKey(Integer uid);

  GrzyKeyActionRes closeApiKey(Integer uid);

  GrzyInviteCodeRes regenerateInviteCode(Integer uid);
}
