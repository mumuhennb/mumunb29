package com.qingka.minimal.sxdk.taishan.exception;

public class TaishanBizEx extends RuntimeException {
  private final int code;

  public TaishanBizEx(int code, String message) {
    super(message);
    this.code = code;
  }

  public int getCode() {
    return code;
  }
}
