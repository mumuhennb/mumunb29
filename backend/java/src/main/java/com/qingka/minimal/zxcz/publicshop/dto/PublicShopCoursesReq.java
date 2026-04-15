package com.qingka.minimal.zxcz.publicshop.dto;

public class PublicShopCoursesReq {
  private String shopToken;
  private String code;
  private String yqm;
  private Integer uid;
  private Integer cid;
  private String school;
  private String account;
  private String password;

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

  public Integer getCid() {
    return cid;
  }

  public void setCid(Integer cid) {
    this.cid = cid;
  }

  public String getSchool() {
    return school;
  }

  public void setSchool(String school) {
    this.school = school;
  }

  public String getAccount() {
    return account;
  }

  public void setAccount(String account) {
    this.account = account;
  }

  public String getPassword() {
    return password;
  }

  public void setPassword(String password) {
    this.password = password;
  }
}
