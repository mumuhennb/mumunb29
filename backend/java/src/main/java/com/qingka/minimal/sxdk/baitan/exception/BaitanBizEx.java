package com.qingka.minimal.sxdk.baitan.exception;

public class BaitanBizEx extends RuntimeException {
  private final int code;

  public BaitanBizEx(int code, String message) {
    super(message);
    this.code = code;
  }

  public int getCode() {
    return code;
  }
}
