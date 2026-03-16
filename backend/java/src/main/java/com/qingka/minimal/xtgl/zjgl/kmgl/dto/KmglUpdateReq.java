package com.qingka.minimal.xtgl.zjgl.kmgl.dto;

public class KmglUpdateReq {
  private String codeKey;
  private String price;
  private Integer status;

  public String getCodeKey() {
    return codeKey;
  }

  public void setCodeKey(String codeKey) {
    this.codeKey = codeKey;
  }

  public String getPrice() {
    return price;
  }

  public void setPrice(String price) {
    this.price = price;
  }

  public Integer getStatus() {
    return status;
  }

  public void setStatus(Integer status) {
    this.status = status;
  }
}
