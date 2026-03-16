package com.qingka.minimal.wkgl.ljxd.dto;

import java.util.List;

public class OrderBatchQueryRequest {
  private Integer cid;
  private String userinfo;
  private List<String> userinfos;

  public Integer getCid() {
    return cid;
  }

  public void setCid(Integer cid) {
    this.cid = cid;
  }

  public String getUserinfo() {
    return userinfo;
  }

  public void setUserinfo(String userinfo) {
    this.userinfo = userinfo;
  }

  public List<String> getUserinfos() {
    return userinfos;
  }

  public void setUserinfos(List<String> userinfos) {
    this.userinfos = userinfos;
  }
}
