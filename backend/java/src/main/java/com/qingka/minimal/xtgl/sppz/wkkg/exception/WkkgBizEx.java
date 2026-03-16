package com.qingka.minimal.xtgl.sppz.wkkg.exception;

public class WkkgBizEx extends RuntimeException {
  private final int code;

  public WkkgBizEx(int code, String message) {
    super(message);
    this.code = code;
  }

  public int getCode() {
    return code;
  }
}

