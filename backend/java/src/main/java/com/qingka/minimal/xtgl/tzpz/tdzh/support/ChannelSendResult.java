package com.qingka.minimal.xtgl.tzpz.tdzh.support;

public class ChannelSendResult {
  private boolean ok;
  private String msg;

  public static ChannelSendResult ok() {
    ChannelSendResult result = new ChannelSendResult();
    result.setOk(true);
    result.setMsg("ok");
    return result;
  }

  public static ChannelSendResult fail(String msg) {
    ChannelSendResult result = new ChannelSendResult();
    result.setOk(false);
    result.setMsg(msg);
    return result;
  }

  public boolean isOk() {
    return ok;
  }

  public void setOk(boolean ok) {
    this.ok = ok;
  }

  public String getMsg() {
    return msg;
  }

  public void setMsg(String msg) {
    this.msg = msg;
  }
}

