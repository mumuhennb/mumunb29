package com.qingka.minimal.xtgl.sppz.spsz.exception;

public class SpszBizEx extends RuntimeException {
  private final int code;

  public SpszBizEx(int code, String message) {
    super(message);
    this.code = code;
  }

  public int getCode() {
    return code;
  }
}
