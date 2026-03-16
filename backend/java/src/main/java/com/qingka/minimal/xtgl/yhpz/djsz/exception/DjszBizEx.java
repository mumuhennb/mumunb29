package com.qingka.minimal.xtgl.yhpz.djsz.exception;

public class DjszBizEx extends RuntimeException {
  private final int code;

  public DjszBizEx(int code, String message) {
    super(message);
    this.code = code;
  }

  public int getCode() {
    return code;
  }
}
