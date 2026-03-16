package com.qingka.minimal.xtgl.sjtj.sjtj.exception;

public class SjtjBizEx extends RuntimeException {
  private final int code;

  public SjtjBizEx(int code, String message) {
    super(message);
    this.code = code;
  }

  public int getCode() {
    return code;
  }
}

