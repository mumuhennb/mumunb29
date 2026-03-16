package com.qingka.minimal.xtgl.tzpz.tdzh.exception;

public class TdzhBizEx extends RuntimeException {
  private final int code;

  public TdzhBizEx(int code, String message) {
    super(message);
    this.code = code;
  }

  public int getCode() {
    return code;
  }
}

