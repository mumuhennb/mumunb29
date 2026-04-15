package com.qingka.minimal.zxcz.publicshop.dto;

public class PublicShopRepayReq {
  private String shopToken;
  private String code;
  private String yqm;
  private Integer uid;
  private String outTradeNo;
  private String paymentMethod;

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

  public String getOutTradeNo() {
    return outTradeNo;
  }

  public void setOutTradeNo(String outTradeNo) {
    this.outTradeNo = outTradeNo;
  }

  public String getPaymentMethod() {
    return paymentMethod;
  }

  public void setPaymentMethod(String paymentMethod) {
    this.paymentMethod = paymentMethod;
  }
}
