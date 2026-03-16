package com.qingka.minimal.zxcz.spfl.dto;

import java.math.BigDecimal;
import java.util.List;

public class SpflBatchIncreaseReq {
  private List<Integer> cids;
  private String mode;
  private BigDecimal value;

  public List<Integer> getCids() {
    return cids;
  }

  public void setCids(List<Integer> cids) {
    this.cids = cids;
  }

  public String getMode() {
    return mode;
  }

  public void setMode(String mode) {
    this.mode = mode;
  }

  public BigDecimal getValue() {
    return value;
  }

  public void setValue(BigDecimal value) {
    this.value = value;
  }
}
