package com.qingka.minimal.xtgl.jcpz.dsrw.exception;

public class DsrwBizEx extends RuntimeException {
  private final int code;

  public DsrwBizEx(int code, String message) {
    super(message);
    this.code = code;
  }

  public int getCode() {
    return code;
  }
}

