package com.qingka.minimal.common;

public class ApiHttpException extends RuntimeException {
  private final int status;
  private final int code;

  public ApiHttpException(int status, String message) {
    this(status, status, message);
  }

  public ApiHttpException(int status, int code, String message) {
    super(message == null ? "" : message);
    this.status = status;
    this.code = code;
  }

  public int getStatus() {
    return status;
  }

  public int getCode() {
    return code;
  }
}
