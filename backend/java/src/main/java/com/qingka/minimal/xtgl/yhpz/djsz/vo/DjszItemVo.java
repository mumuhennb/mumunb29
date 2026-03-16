package com.qingka.minimal.xtgl.yhpz.djsz.vo;

public class DjszItemVo {
  private Integer id;
  private Integer sortOrder;
  private String levelName;
  private String levelRate;
  private String openPrice;
  private Integer addAgentFeeEnabled;
  private Integer priceChangeFeeEnabled;
  private Integer enabled;
  private String createdAt;

  public Integer getId() {
    return id;
  }

  public void setId(Integer id) {
    this.id = id;
  }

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

  public String getLevelRate() {
    return levelRate;
  }

  public void setLevelRate(String levelRate) {
    this.levelRate = levelRate;
  }

  public String getOpenPrice() {
    return openPrice;
  }

  public void setOpenPrice(String openPrice) {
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

  public String getCreatedAt() {
    return createdAt;
  }

  public void setCreatedAt(String createdAt) {
    this.createdAt = createdAt;
  }
}
