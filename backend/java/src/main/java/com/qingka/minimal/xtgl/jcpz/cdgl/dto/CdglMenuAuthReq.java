package com.qingka.minimal.xtgl.jcpz.cdgl.dto;

public class CdglMenuAuthReq {
  private String authMark;
  private String authName;
  private String oldMark;
  private Integer authSort;
  private Integer status;

  public String getAuthMark() {
    return authMark;
  }

  public void setAuthMark(String authMark) {
    this.authMark = authMark;
  }

  public String getAuthName() {
    return authName;
  }

  public void setAuthName(String authName) {
    this.authName = authName;
  }

  public String getOldMark() {
    return oldMark;
  }

  public void setOldMark(String oldMark) {
    this.oldMark = oldMark;
  }

  public Integer getAuthSort() {
    return authSort;
  }

  public void setAuthSort(Integer authSort) {
    this.authSort = authSort;
  }

  public Integer getStatus() {
    return status;
  }

  public void setStatus(Integer status) {
    this.status = status;
  }
}

