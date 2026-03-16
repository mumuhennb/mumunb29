package com.qingka.minimal.zxcz.zxsc.dto;

public class ZxscSaveReq {
  private String shopMsg;
  private String isdf;
  private String txAccount;
  private String codepayUrl;
  private String codepayId;
  private String codepayKey;
  private String paymentMethods;
  private String template;

  public String getShopMsg() {
    return shopMsg;
  }

  public void setShopMsg(String shopMsg) {
    this.shopMsg = shopMsg;
  }

  public String getIsdf() {
    return isdf;
  }

  public void setIsdf(String isdf) {
    this.isdf = isdf;
  }

  public String getTxAccount() {
    return txAccount;
  }

  public void setTxAccount(String txAccount) {
    this.txAccount = txAccount;
  }

  public String getCodepayUrl() {
    return codepayUrl;
  }

  public void setCodepayUrl(String codepayUrl) {
    this.codepayUrl = codepayUrl;
  }

  public String getCodepayId() {
    return codepayId;
  }

  public void setCodepayId(String codepayId) {
    this.codepayId = codepayId;
  }

  public String getCodepayKey() {
    return codepayKey;
  }

  public void setCodepayKey(String codepayKey) {
    this.codepayKey = codepayKey;
  }

  public String getPaymentMethods() {
    return paymentMethods;
  }

  public void setPaymentMethods(String paymentMethods) {
    this.paymentMethods = paymentMethods;
  }

  public String getTemplate() {
    return template;
  }

  public void setTemplate(String template) {
    this.template = template;
  }
}
