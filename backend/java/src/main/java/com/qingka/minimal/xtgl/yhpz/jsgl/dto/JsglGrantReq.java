package com.qingka.minimal.xtgl.yhpz.jsgl.dto;

public class JsglGrantReq {
  private Integer menuId;
  private String grantType;
  private String authMark;

  public Integer getMenuId() {
    return menuId;
  }

  public void setMenuId(Integer menuId) {
    this.menuId = menuId;
  }

  public String getGrantType() {
    return grantType;
  }

  public void setGrantType(String grantType) {
    this.grantType = grantType;
  }

  public String getAuthMark() {
    return authMark;
  }

  public void setAuthMark(String authMark) {
    this.authMark = authMark;
  }
}
