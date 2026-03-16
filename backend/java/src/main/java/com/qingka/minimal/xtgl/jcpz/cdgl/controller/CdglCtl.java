package com.qingka.minimal.xtgl.jcpz.cdgl.controller;

import com.qingka.minimal.common.Code;
import com.qingka.minimal.common.Resp;
import com.qingka.minimal.xtgl.jcpz.cdgl.dto.CdglMenuAuthReq;
import com.qingka.minimal.xtgl.jcpz.cdgl.dto.CdglMenuModuleReq;
import com.qingka.minimal.xtgl.jcpz.cdgl.dto.CdglMenuSaveReq;
import com.qingka.minimal.xtgl.jcpz.cdgl.exception.CdglBizEx;
import com.qingka.minimal.xtgl.jcpz.cdgl.service.CdglSvc;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController("xtglJcpzCdglCtl")
@RequestMapping("/api/xtgl/jcpz/cdgl")
public class CdglCtl {
  private final CdglSvc cdglSvc;

  public CdglCtl(CdglSvc cdglSvc) {
    this.cdglSvc = cdglSvc;
  }

  @GetMapping("/lb")
  public Resp<List<Map<String, Object>>> lb(@RequestParam(value = "all", required = false) Integer all) {
    try {
      boolean includeDisabled = all != null && all == 1;
      return Resp.success(cdglSvc.listMenuTree(includeDisabled));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/xq/{id}")
  public Resp<Map<String, Object>> xq(@PathVariable("id") Integer id) {
    try {
      return Resp.success(cdglSvc.getMenuDetail(id));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/xz")
  public Resp<Map<String, Object>> xz(@RequestBody(required = false) CdglMenuSaveReq req) {
    try {
      Integer id = cdglSvc.createMenu(req);
      Map<String, Object> data = new LinkedHashMap<>();
      data.put("id", id);
      return Resp.success(data);
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/xg/{id}")
  public Resp<Map<String, Object>> xg(
    @PathVariable("id") Integer id,
    @RequestBody(required = false) CdglMenuSaveReq req
  ) {
    try {
      cdglSvc.updateMenu(id, req);
      Map<String, Object> data = new LinkedHashMap<>();
      data.put("id", id);
      return Resp.success(data);
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/sc/{id}")
  public Resp<Boolean> sc(@PathVariable("id") Integer id) {
    try {
      cdglSvc.deleteMenu(id);
      return Resp.success(true);
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/an/xz/{menuId}")
  public Resp<Boolean> addAuth(
    @PathVariable("menuId") Integer menuId,
    @RequestBody(required = false) CdglMenuAuthReq req
  ) {
    try {
      cdglSvc.addMenuAuth(menuId, req);
      return Resp.success(true);
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/an/xg/{menuId}")
  public Resp<Boolean> updateAuth(
    @PathVariable("menuId") Integer menuId,
    @RequestBody(required = false) CdglMenuAuthReq req
  ) {
    try {
      String oldMark = req == null ? null : req.getOldMark();
      cdglSvc.updateMenuAuth(menuId, oldMark, req);
      return Resp.success(true);
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/an/sc/{menuId}")
  public Resp<Boolean> deleteAuth(
    @PathVariable("menuId") Integer menuId,
    @RequestBody(required = false) CdglMenuAuthReq req
  ) {
    try {
      String authMark = req == null ? null : req.getAuthMark();
      cdglSvc.deleteMenuAuth(menuId, authMark);
      return Resp.success(true);
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/mk/xz/{menuId}")
  public Resp<Boolean> addModule(
    @PathVariable("menuId") Integer menuId,
    @RequestBody(required = false) CdglMenuModuleReq req
  ) {
    try {
      cdglSvc.addMenuModule(menuId, req);
      return Resp.success(true);
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/mk/xg/{menuId}")
  public Resp<Boolean> updateModule(
    @PathVariable("menuId") Integer menuId,
    @RequestBody(required = false) CdglMenuModuleReq req
  ) {
    try {
      String oldKey = req == null ? null : req.getOldKey();
      cdglSvc.updateMenuModule(menuId, oldKey, req);
      return Resp.success(true);
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/mk/sc/{menuId}")
  public Resp<Boolean> deleteModule(
    @PathVariable("menuId") Integer menuId,
    @RequestBody(required = false) CdglMenuModuleReq req
  ) {
    try {
      String moduleKey = req == null ? null : req.getModuleKey();
      cdglSvc.deleteMenuModule(menuId, moduleKey);
      return Resp.success(true);
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  private <T> Resp<T> fail(RuntimeException ex) {
    if (ex instanceof CdglBizEx bizEx) {
      return Resp.fail(bizEx.getCode(), bizEx.getMessage());
    }
    return Resp.fail(Code.ERROR, ex.getMessage());
  }
}

