package com.qingka.minimal.common;

public class Resp<T> {
    private int code;
    private String msg;
    private T data;

    public Resp() {
    }

    public Resp(int code, String msg, T data) {
        this.code = code;
        this.msg = msg;
        this.data = data;
    }

    public static <T> Resp<T> success(T data) {
        return new Resp<>(Code.SUCCESS, "ok", data);
    }

    public static <T> Resp<T> fail(int code, String msg) {
        return new Resp<>(code, msg, null);
    }

    public int getCode() {
        return code;
    }

    public void setCode(int code) {
        this.code = code;
    }

    public String getMsg() {
        return msg;
    }

    public void setMsg(String msg) {
        this.msg = msg;
    }

    public T getData() {
        return data;
    }

    public void setData(T data) {
        this.data = data;
    }
}

