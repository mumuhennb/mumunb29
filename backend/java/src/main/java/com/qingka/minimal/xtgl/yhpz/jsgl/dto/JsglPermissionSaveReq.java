package com.qingka.minimal.xtgl.yhpz.jsgl.dto;

import java.util.List;

public class JsglPermissionSaveReq {
  private List<Integer> menuIds;
  private List<JsglGrantReq> authList;

  public List<Integer> getMenuIds() {
    return menuIds;
  }

  public void setMenuIds(List<Integer> menuIds) {
    this.menuIds = menuIds;
  }

  public List<JsglGrantReq> getAuthList() {
    return authList;
  }

  public void setAuthList(List<JsglGrantReq> authList) {
    this.authList = authList;
  }
}
