package com.qingka.minimal.xtgl.xtxx.btzy.exception;

public class BtzyBizEx extends RuntimeException {
  private final int code;

  public BtzyBizEx(int code, String message) {
    super(message);
    this.code = code;
  }

  public int getCode() {
    return code;
  }
}

