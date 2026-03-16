package com.qingka.minimal.grzx.dlgl.dto;

import java.math.BigDecimal;

public class DlglLevelItem {
  private Integer sort;
  private String name;
  private BigDecimal rate;
  private BigDecimal money;

  public Integer getSort() {
    return sort;
  }

  public void setSort(Integer sort) {
    this.sort = sort;
  }

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  public BigDecimal getRate() {
    return rate;
  }

  public void setRate(BigDecimal rate) {
    this.rate = rate;
  }

  public BigDecimal getMoney() {
    return money;
  }

  public void setMoney(BigDecimal money) {
    this.money = money;
  }
}
