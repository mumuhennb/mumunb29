package com.qingka.minimal.sxdk.appui.exception;

public class AppuiBizEx extends RuntimeException {
  private final int code;

  public AppuiBizEx(int code, String message) {
    super(message);
    this.code = code;
  }

  public int getCode() {
    return code;
  }
}
