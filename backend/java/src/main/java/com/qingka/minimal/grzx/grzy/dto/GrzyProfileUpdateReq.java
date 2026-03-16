package com.qingka.minimal.grzx.grzy.dto;

import java.math.BigDecimal;

public class GrzyProfileUpdateReq {
  private String name;
  private String pass;
  private BigDecimal yqprice;
  private String qq;
  private String wx;
  private String tgBotToken;
  private String tgChatId;
  private String notice;
  private String email;
  private String wxshowdoc;

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  public String getPass() {
    return pass;
  }

  public void setPass(String pass) {
    this.pass = pass;
  }

  public BigDecimal getYqprice() {
    return yqprice;
  }

  public void setYqprice(BigDecimal yqprice) {
    this.yqprice = yqprice;
  }

  public String getQq() {
    return qq;
  }

  public void setQq(String qq) {
    this.qq = qq;
  }

  public String getWx() {
    return wx;
  }

  public void setWx(String wx) {
    this.wx = wx;
  }

  public String getTgBotToken() {
    return tgBotToken;
  }

  public void setTgBotToken(String tgBotToken) {
    this.tgBotToken = tgBotToken;
  }

  public String getTgChatId() {
    return tgChatId;
  }

  public void setTgChatId(String tgChatId) {
    this.tgChatId = tgChatId;
  }

  public String getNotice() {
    return notice;
  }

  public void setNotice(String notice) {
    this.notice = notice;
  }

  public String getEmail() {
    return email;
  }

  public void setEmail(String email) {
    this.email = email;
  }

  public String getWxshowdoc() {
    return wxshowdoc;
  }

  public void setWxshowdoc(String wxshowdoc) {
    this.wxshowdoc = wxshowdoc;
  }
}
