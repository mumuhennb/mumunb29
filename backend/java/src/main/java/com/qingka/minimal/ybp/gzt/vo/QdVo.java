package com.qingka.minimal.ybp.gzt.vo;

public class QdVo {
    private boolean ok;
    private String msg;
    private String time;

    public QdVo() {
    }

    public QdVo(boolean ok, String msg, String time) {
        this.ok = ok;
        this.msg = msg;
        this.time = time;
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

    public String getTime() {
        return time;
    }

    public void setTime(String time) {
        this.time = time;
    }
}
