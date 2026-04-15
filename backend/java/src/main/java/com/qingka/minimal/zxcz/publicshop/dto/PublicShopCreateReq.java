package com.qingka.minimal.zxcz.publicshop.dto;

import java.util.List;

public class PublicShopCreateReq {
  private String shopToken;
  private String code;
  private String yqm;
  private Integer uid;
  private Integer cid;
  private String school;
  private String account;
  private String password;
  private String paymentMethod;
  private List<PublicShopCourseReq> courses;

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

  public String getPaymentMethod() {
    return paymentMethod;
  }

  public void setPaymentMethod(String paymentMethod) {
    this.paymentMethod = paymentMethod;
  }

  public List<PublicShopCourseReq> getCourses() {
    return courses;
  }

  public void setCourses(List<PublicShopCourseReq> courses) {
    this.courses = courses;
  }
}
