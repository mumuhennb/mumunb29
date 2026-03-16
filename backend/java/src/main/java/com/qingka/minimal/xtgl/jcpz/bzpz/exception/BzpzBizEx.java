package com.qingka.minimal.xtgl.jcpz.bzpz.exception;

public class BzpzBizEx extends RuntimeException {
  private final int code;

  public BzpzBizEx(int code, String message) {
    super(message);
    this.code = code;
  }

  public int getCode() {
    return code;
  }
}
