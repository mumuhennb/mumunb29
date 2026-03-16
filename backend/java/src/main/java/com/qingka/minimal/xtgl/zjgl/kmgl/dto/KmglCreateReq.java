package com.qingka.minimal.xtgl.zjgl.kmgl.dto;

public class KmglCreateReq {
  private String codeKey;
  private String price;
  private Integer quantity;
  private Integer limitPerBatch;
  private String expireAt;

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

  public Integer getQuantity() {
    return quantity;
  }

  public void setQuantity(Integer quantity) {
    this.quantity = quantity;
  }

  public Integer getLimitPerBatch() {
    return limitPerBatch;
  }

  public void setLimitPerBatch(Integer limitPerBatch) {
    this.limitPerBatch = limitPerBatch;
  }

  public String getExpireAt() {
    return expireAt;
  }

  public void setExpireAt(String expireAt) {
    this.expireAt = expireAt;
  }
}
