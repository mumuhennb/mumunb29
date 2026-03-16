package com.qingka.minimal.xtgl.jcpz.cdgl.exception;

public class CdglBizEx extends RuntimeException {
  private final int code;

  public CdglBizEx(int code, String message) {
    super(message);
    this.code = code;
  }

  public int getCode() {
    return code;
  }
}

