package com.qingka.minimal.grzx.dlgl.dto;

import java.math.BigDecimal;

public class DlglRateReq {
  private Integer uid;
  private BigDecimal addprice;

  public Integer getUid() {
    return uid;
  }

  public void setUid(Integer uid) {
    this.uid = uid;
  }

  public BigDecimal getAddprice() {
    return addprice;
  }

  public void setAddprice(BigDecimal addprice) {
    this.addprice = addprice;
  }
}
