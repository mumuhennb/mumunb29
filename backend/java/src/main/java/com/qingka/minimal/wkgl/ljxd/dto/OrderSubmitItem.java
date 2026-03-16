package com.qingka.minimal.wkgl.ljxd.dto;

public class OrderSubmitItem {
  private String userinfo;
  private String userName;
  private OrderCourseData data;

  public String getUserinfo() {
    return userinfo;
  }

  public void setUserinfo(String userinfo) {
    this.userinfo = userinfo;
  }

  public String getUserName() {
    return userName;
  }

  public void setUserName(String userName) {
    this.userName = userName;
  }

  public OrderCourseData getData() {
    return data;
  }

  public void setData(OrderCourseData data) {
    this.data = data;
  }
}

