package com.qingka.minimal.wkgl.ljxd.dto;

public class LegacyResult {
  private int code;
  private String msg;
  private Object data;

  public LegacyResult() {
  }

  public LegacyResult(int code, String msg, Object data) {
    this.code = code;
    this.msg = msg;
    this.data = data;
  }

  public static LegacyResult ok(String msg, Object data) {
    return new LegacyResult(1, msg, data);
  }

  public static LegacyResult ok(String msg) {
    return new LegacyResult(1, msg, null);
  }

  public static LegacyResult fail(String msg) {
    return new LegacyResult(-1, msg, null);
  }

  public int getCode() {
    return code;
  }

  public void setCode(int code) {
    this.code = code;
  }

  public String getMsg() {
    return msg;
  }

  public void setMsg(String msg) {
    this.msg = msg;
  }

  public Object getData() {
    return data;
  }

  public void setData(Object data) {
    this.data = data;
  }
}

