package com.qingka.minimal.ybp.ssgg.dto;

public class LbReq {
    public Integer current;
    public Integer page;
    public Integer size;
    public String status;
    public String type;

    public Integer resolvePage() {
        return current != null ? current : page;
    }

    public String resolveStatus() {
        return status != null ? status : type;
    }
}
