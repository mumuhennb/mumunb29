package com.qingka.minimal.xtgl.hdpz.hdpz.exception;

public class HdpzBizEx extends RuntimeException {
  private final int code;

  public HdpzBizEx(int code, String message) {
    super(message);
    this.code = code;
  }

  public int getCode() {
    return code;
  }
}
