package com.qingka.minimal.lwxd.yylw.exception;

public class YylwBizEx extends RuntimeException {
  private final int code;

  public YylwBizEx(int code, String message) {
    super(message);
    this.code = code;
  }

  public int getCode() {
    return code;
  }
}
