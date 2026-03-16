package com.qingka.minimal.xtgl.zypz.zygl.exception;

public class ZyglBizEx extends RuntimeException {
  private final int code;

  public ZyglBizEx(int code, String message) {
    super(message);
    this.code = code;
  }

  public int getCode() {
    return code;
  }
}



