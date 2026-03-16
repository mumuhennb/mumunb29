package com.qingka.minimal.xtgl.sjtj.phb.exception;

public class PhbBizEx extends RuntimeException {
  private final int code;

  public PhbBizEx(int code, String message) {
    super(message);
    this.code = code;
  }

  public int getCode() {
    return code;
  }
}
