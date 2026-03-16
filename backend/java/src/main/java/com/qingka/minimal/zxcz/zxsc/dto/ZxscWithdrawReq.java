package com.qingka.minimal.zxcz.zxsc.dto;

import java.math.BigDecimal;

public class ZxscWithdrawReq {
  private BigDecimal money;
  private String type;
  private String account;

  public BigDecimal getMoney() {
    return money;
  }

  public void setMoney(BigDecimal money) {
    this.money = money;
  }

  public String getType() {
    return type;
  }

  public void setType(String type) {
    this.type = type;
  }

  public String getAccount() {
    return account;
  }

  public void setAccount(String account) {
    this.account = account;
  }
}
