package com.qingka.minimal.djbz.ddfk.exception;

public class DdfkBizEx extends RuntimeException {
  private final int code;

  public DdfkBizEx(int code, String message) {
    super(message);
    this.code = code;
  }

  public int getCode() {
    return code;
  }
}
