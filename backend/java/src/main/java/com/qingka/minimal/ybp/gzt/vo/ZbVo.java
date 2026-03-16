package com.qingka.minimal.ybp.gzt.vo;

import java.math.BigDecimal;
import java.util.Map;

public class ZbVo {
    private BigDecimal money;
    private BigDecimal zcz;
    private String lastQdTime;
    private Map<String, Object> dashboard;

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

    public String getLastQdTime() {
        return lastQdTime;
    }

    public void setLastQdTime(String lastQdTime) {
        this.lastQdTime = lastQdTime;
    }

    public Map<String, Object> getDashboard() {
        return dashboard;
    }

    public void setDashboard(Map<String, Object> dashboard) {
        this.dashboard = dashboard;
    }
}
