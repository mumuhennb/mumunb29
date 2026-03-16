package com.qingka.minimal.xtgl.zjgl.mjsz.exception;

public class MjszBizEx extends RuntimeException {
  private final int code;

  public MjszBizEx(int code, String message) {
    super(message);
    this.code = code;
  }

  public int getCode() {
    return code;
  }
}
