package com.qingka.minimal.xtgl.yhpz.djsz.dto;

import java.math.BigDecimal;

public class DjszUpdateReq {
  private Integer sortOrder;
  private String levelName;
  private BigDecimal levelRate;
  private BigDecimal openPrice;
  private Integer addAgentFeeEnabled;
  private Integer priceChangeFeeEnabled;
  private Integer enabled;

  public Integer getSortOrder() {
    return sortOrder;
  }

  public void setSortOrder(Integer sortOrder) {
    this.sortOrder = sortOrder;
  }

  public String getLevelName() {
    return levelName;
  }

  public void setLevelName(String levelName) {
    this.levelName = levelName;
  }

  public BigDecimal getLevelRate() {
    return levelRate;
  }

  public void setLevelRate(BigDecimal levelRate) {
    this.levelRate = levelRate;
  }

  public BigDecimal getOpenPrice() {
    return openPrice;
  }

  public void setOpenPrice(BigDecimal openPrice) {
    this.openPrice = openPrice;
  }

  public Integer getAddAgentFeeEnabled() {
    return addAgentFeeEnabled;
  }

  public void setAddAgentFeeEnabled(Integer addAgentFeeEnabled) {
    this.addAgentFeeEnabled = addAgentFeeEnabled;
  }

  public Integer getPriceChangeFeeEnabled() {
    return priceChangeFeeEnabled;
  }

  public void setPriceChangeFeeEnabled(Integer priceChangeFeeEnabled) {
    this.priceChangeFeeEnabled = priceChangeFeeEnabled;
  }

  public Integer getEnabled() {
    return enabled;
  }

  public void setEnabled(Integer enabled) {
    this.enabled = enabled;
  }
}
