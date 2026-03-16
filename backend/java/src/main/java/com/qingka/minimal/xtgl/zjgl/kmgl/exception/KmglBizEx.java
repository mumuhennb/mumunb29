package com.qingka.minimal.xtgl.zjgl.kmgl.exception;

public class KmglBizEx extends RuntimeException {
  private final int code;

  public KmglBizEx(int code, String message) {
    super(message);
    this.code = code;
  }

  public int getCode() {
    return code;
  }
}
