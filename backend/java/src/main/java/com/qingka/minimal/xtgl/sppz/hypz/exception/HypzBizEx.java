package com.qingka.minimal.xtgl.sppz.hypz.exception;

public class HypzBizEx extends RuntimeException {
  private final int code;

  public HypzBizEx(int code, String message) {
    super(message);
    this.code = code;
  }

  public int getCode() {
    return code;
  }
}
