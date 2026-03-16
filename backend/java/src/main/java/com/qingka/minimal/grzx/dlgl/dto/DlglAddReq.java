package com.qingka.minimal.grzx.dlgl.dto;

import java.math.BigDecimal;

public class DlglAddReq {
  private String name;
  private String user;
  private String pass;
  private BigDecimal addprice;

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  public String getUser() {
    return user;
  }

  public void setUser(String user) {
    this.user = user;
  }

  public String getPass() {
    return pass;
  }

  public void setPass(String pass) {
    this.pass = pass;
  }

  public BigDecimal getAddprice() {
    return addprice;
  }

  public void setAddprice(BigDecimal addprice) {
    this.addprice = addprice;
  }
}
