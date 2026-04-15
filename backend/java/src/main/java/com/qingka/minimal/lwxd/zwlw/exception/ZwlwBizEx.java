package com.qingka.minimal.lwxd.zwlw.exception;

public class ZwlwBizEx extends RuntimeException {
  private final int code;

  public ZwlwBizEx(int code, String message) {
    super(message);
    this.code = code;
  }

  public int getCode() {
    return code;
  }
}
