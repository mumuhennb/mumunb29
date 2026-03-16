package com.qingka.minimal.xtgl.zjgl.mjsz.dto;

import java.util.List;

public class MjszCreateReq {
  private Integer type;
  private Integer uid;
  private Integer mode;
  private String price;
  private Integer cid;
  private List<Integer> cidList;

  public Integer getType() {
    return type;
  }

  public void setType(Integer type) {
    this.type = type;
  }

  public Integer getUid() {
    return uid;
  }

  public void setUid(Integer uid) {
    this.uid = uid;
  }

  public Integer getMode() {
    return mode;
  }

  public void setMode(Integer mode) {
    this.mode = mode;
  }

  public String getPrice() {
    return price;
  }

  public void setPrice(String price) {
    this.price = price;
  }

  public Integer getCid() {
    return cid;
  }

  public void setCid(Integer cid) {
    this.cid = cid;
  }

  public List<Integer> getCidList() {
    return cidList;
  }

  public void setCidList(List<Integer> cidList) {
    this.cidList = cidList;
  }
}
