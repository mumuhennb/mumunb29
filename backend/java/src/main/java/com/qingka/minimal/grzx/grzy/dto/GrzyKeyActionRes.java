package com.qingka.minimal.grzx.grzy.dto;

import java.math.BigDecimal;

public class GrzyKeyActionRes {
  private String msg;
  private String key;
  private BigDecimal cost;
  private boolean free;

  public String getMsg() {
    return msg;
  }

  public void setMsg(String msg) {
    this.msg = msg;
  }

  public String getKey() {
    return key;
  }

  public void setKey(String key) {
    this.key = key;
  }

  public BigDecimal getCost() {
    return cost;
  }

  public void setCost(BigDecimal cost) {
    this.cost = cost;
  }

  public boolean isFree() {
    return free;
  }

  public void setFree(boolean free) {
    this.free = free;
  }
}
