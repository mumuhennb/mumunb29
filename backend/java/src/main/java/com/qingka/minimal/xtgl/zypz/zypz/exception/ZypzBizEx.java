package com.qingka.minimal.xtgl.zypz.zypz.exception;

public class ZypzBizEx extends RuntimeException {
  private final int code;

  public ZypzBizEx(int code, String message) {
    super(message);
    this.code = code;
  }

  public int getCode() {
    return code;
  }
}

