package com.qingka.minimal.xtgl.sjtj.xhz.exception;

public class XhzBizEx extends RuntimeException {
  private final int code;

  public XhzBizEx(int code, String message) {
    super(message);
    this.code = code;
  }

  public int getCode() {
    return code;
  }
}
