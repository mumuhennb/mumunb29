package com.qingka.minimal.xtgl.zjgl.czjl.exception;

public class CzjlBizEx extends RuntimeException {
  private final int code;

  public CzjlBizEx(int code, String message) {
    super(message);
    this.code = code;
  }

  public int getCode() {
    return code;
  }
}
