package com.qingka.minimal.xtgl.jcpz.cdgl.service;

import com.qingka.minimal.xtgl.jcpz.cdgl.dto.CdglMenuAuthReq;
import com.qingka.minimal.xtgl.jcpz.cdgl.dto.CdglMenuModuleReq;
import com.qingka.minimal.xtgl.jcpz.cdgl.dto.CdglMenuSaveReq;
import java.util.List;
import java.util.Map;

public interface CdglSvc {
  List<Map<String, Object>> listMenuTree(boolean includeDisabled);

  Map<String, Object> getMenuDetail(Integer id);

  Integer createMenu(CdglMenuSaveReq request);

  void updateMenu(Integer id, CdglMenuSaveReq request);

  void deleteMenu(Integer id);

  void addMenuAuth(Integer menuId, CdglMenuAuthReq request);

  void updateMenuAuth(Integer menuId, String oldMark, CdglMenuAuthReq request);

  void deleteMenuAuth(Integer menuId, String authMark);

  void addMenuModule(Integer menuId, CdglMenuModuleReq request);

  void updateMenuModule(Integer menuId, String oldKey, CdglMenuModuleReq request);

  void deleteMenuModule(Integer menuId, String moduleKey);
}

