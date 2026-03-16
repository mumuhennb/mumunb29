package com.qingka.minimal.djbz.bzzx.exception;

public class BzzxBizEx extends RuntimeException {
  private final int code;

  public BzzxBizEx(int code, String message) {
    super(message);
    this.code = code;
  }

  public int getCode() {
    return code;
  }
}

