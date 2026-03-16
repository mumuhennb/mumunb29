package com.qingka.minimal.xtgl.yhpz.djsz.entity;

import java.math.BigDecimal;

public class DjszEnt {
  private Integer id;
  private Integer sort;
  private String name;
  private BigDecimal rate;
  private BigDecimal money;
  private String addkf;
  private String gjkf;
  private String status;
  private String time;
  private String czAuth;

  public Integer getId() {
    return id;
  }

  public void setId(Integer id) {
    this.id = id;
  }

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

  public String getAddkf() {
    return addkf;
  }

  public void setAddkf(String addkf) {
    this.addkf = addkf;
  }

  public String getGjkf() {
    return gjkf;
  }

  public void setGjkf(String gjkf) {
    this.gjkf = gjkf;
  }

  public String getStatus() {
    return status;
  }

  public void setStatus(String status) {
    this.status = status;
  }

  public String getTime() {
    return time;
  }

  public void setTime(String time) {
    this.time = time;
  }

  public String getCzAuth() {
    return czAuth;
  }

  public void setCzAuth(String czAuth) {
    this.czAuth = czAuth;
  }
}
