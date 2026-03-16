package com.qingka.minimal.grzx.tzsz.dto;

import java.util.Map;

public class TzszTestRes {
  private boolean okAny;
  private String msg;
  private Map<String, String> detail;

  public boolean isOkAny() {
    return okAny;
  }

  public void setOkAny(boolean okAny) {
    this.okAny = okAny;
  }

  public String getMsg() {
    return msg;
  }

  public void setMsg(String msg) {
    this.msg = msg;
  }

  public Map<String, String> getDetail() {
    return detail;
  }

  public void setDetail(Map<String, String> detail) {
    this.detail = detail;
  }
}
