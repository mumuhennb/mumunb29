package com.qingka.minimal.xtgl.yhpz.jsgl.exception;

public class JsglBizEx extends RuntimeException {
  private final int code;

  public JsglBizEx(int code, String message) {
    super(message);
    this.code = code;
  }

  public int getCode() {
    return code;
  }
}
