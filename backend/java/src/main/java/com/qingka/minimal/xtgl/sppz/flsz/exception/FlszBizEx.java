package com.qingka.minimal.xtgl.sppz.flsz.exception;

public class FlszBizEx extends RuntimeException {
  private final int code;

  public FlszBizEx(int code, String message) {
    super(message);
    this.code = code;
  }

  public int getCode() {
    return code;
  }
}
