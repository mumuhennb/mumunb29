package com.qingka.minimal.xtgl.hdpz.hdgl.exception;

public class HdglBizEx extends RuntimeException {
  private final int code;

  public HdglBizEx(int code, String message) {
    super(message);
    this.code = code;
  }

  public int getCode() {
    return code;
  }
}
