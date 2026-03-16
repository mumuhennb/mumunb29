package com.qingka.minimal.wkgl.ljxd.dto;

import java.util.List;

public class OrderSubmitRequest {
  private Integer cid;
  private String userinfo;
  private String nochake;
  private String shichang;
  private String score;
  private String xiuxi;
  private String jiaojuan;
  private String anquan;
  private List<OrderSubmitItem> data;

  public Integer getCid() {
    return cid;
  }

  public void setCid(Integer cid) {
    this.cid = cid;
  }

  public String getUserinfo() {
    return userinfo;
  }

  public void setUserinfo(String userinfo) {
    this.userinfo = userinfo;
  }

  public String getNochake() {
    return nochake;
  }

  public void setNochake(String nochake) {
    this.nochake = nochake;
  }

  public String getShichang() {
    return shichang;
  }

  public void setShichang(String shichang) {
    this.shichang = shichang;
  }

  public String getScore() {
    return score;
  }

  public void setScore(String score) {
    this.score = score;
  }

  public String getXiuxi() {
    return xiuxi;
  }

  public void setXiuxi(String xiuxi) {
    this.xiuxi = xiuxi;
  }

  public String getJiaojuan() {
    return jiaojuan;
  }

  public void setJiaojuan(String jiaojuan) {
    this.jiaojuan = jiaojuan;
  }

  public String getAnquan() {
    return anquan;
  }

  public void setAnquan(String anquan) {
    this.anquan = anquan;
  }

  public List<OrderSubmitItem> getData() {
    return data;
  }

  public void setData(List<OrderSubmitItem> data) {
    this.data = data;
  }
}
