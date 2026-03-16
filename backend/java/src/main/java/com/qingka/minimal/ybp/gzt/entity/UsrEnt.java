package com.qingka.minimal.ybp.gzt.entity;

import java.math.BigDecimal;

public class UsrEnt {
    private Integer uid;
    private Integer uuid;
    private String user;
    private String name;
    private BigDecimal money;
    private BigDecimal zcz;
    private String addtime;

    public Integer getUid() {
        return uid;
    }

    public void setUid(Integer uid) {
        this.uid = uid;
    }

    public Integer getUuid() {
        return uuid;
    }

    public void setUuid(Integer uuid) {
        this.uuid = uuid;
    }

    public String getUser() {
        return user;
    }

    public void setUser(String user) {
        this.user = user;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public BigDecimal getMoney() {
        return money;
    }

    public void setMoney(BigDecimal money) {
        this.money = money;
    }

    public BigDecimal getZcz() {
        return zcz;
    }

    public void setZcz(BigDecimal zcz) {
        this.zcz = zcz;
    }

    public String getAddtime() {
        return addtime;
    }

    public void setAddtime(String addtime) {
        this.addtime = addtime;
    }
}
