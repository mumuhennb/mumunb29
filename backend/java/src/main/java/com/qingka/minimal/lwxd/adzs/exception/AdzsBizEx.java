package com.qingka.minimal.lwxd.adzs.exception;

public class AdzsBizEx extends RuntimeException {
  private final int code;

  public AdzsBizEx(int code, String message) {
    super(message);
    this.code = code;
  }

  public int getCode() {
    return code;
  }
}

