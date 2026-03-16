package com.qingka.minimal.xtgl.zjgl.txsh.exception;

public class TxshBizEx extends RuntimeException {
  private final int code;

  public TxshBizEx(int code, String message) {
    super(message);
    this.code = code;
  }

  public int getCode() {
    return code;
  }
}
