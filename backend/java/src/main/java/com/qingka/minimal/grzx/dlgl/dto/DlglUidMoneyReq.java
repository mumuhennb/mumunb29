package com.qingka.minimal.grzx.dlgl.dto;

import java.math.BigDecimal;

public class DlglUidMoneyReq {
  private Integer uid;
  private BigDecimal money;

  public Integer getUid() {
    return uid;
  }

  public void setUid(Integer uid) {
    this.uid = uid;
  }

  public BigDecimal getMoney() {
    return money;
  }

  public void setMoney(BigDecimal money) {
    this.money = money;
  }
}
