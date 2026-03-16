package com.qingka.minimal.xtgl.sppz.yjdj.exception;

public class YjdjBizEx extends RuntimeException {
  private final int code;

  public YjdjBizEx(int code, String message) {
    super(message);
    this.code = code;
  }

  public int getCode() {
    return code;
  }
}
