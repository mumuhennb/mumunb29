package com.qingka.minimal.zxcz.publicshop.dto;

public class PublicShopOrderActionReq {
  private String shopToken;
  private String code;
  private String yqm;
  private Integer uid;
  private Integer oid;

  public String getShopToken() {
    return shopToken;
  }

  public void setShopToken(String shopToken) {
    this.shopToken = shopToken;
  }

  public String getCode() {
    return code;
  }

  public void setCode(String code) {
    this.code = code;
  }

  public String getYqm() {
    return yqm;
  }

  public void setYqm(String yqm) {
    this.yqm = yqm;
  }

  public Integer getUid() {
    return uid;
  }

  public void setUid(Integer uid) {
    this.uid = uid;
  }

  public Integer getOid() {
    return oid;
  }

  public void setOid(Integer oid) {
    this.oid = oid;
  }
}
