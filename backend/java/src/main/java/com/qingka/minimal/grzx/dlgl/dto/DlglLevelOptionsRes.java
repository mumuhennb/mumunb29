package com.qingka.minimal.grzx.dlgl.dto;

import java.math.BigDecimal;
import java.util.List;

public class DlglLevelOptionsRes {
  private List<DlglLevelItem> levels;
  private BigDecimal currentAddPrice;
  private BigDecimal userKtmoney;
  private String defaultPass;
  private Boolean admin;
  private Boolean crossRechargeEnabled;
  private Boolean userHtkhEnabled;
  private Boolean flatOpenAllowed;
  private BigDecimal agentFlatOpenExtraFee;
  private BigDecimal apiKeyOpenFee;

  public List<DlglLevelItem> getLevels() {
    return levels;
  }

  public void setLevels(List<DlglLevelItem> levels) {
    this.levels = levels;
  }

  public BigDecimal getCurrentAddPrice() {
    return currentAddPrice;
  }

  public void setCurrentAddPrice(BigDecimal currentAddPrice) {
    this.currentAddPrice = currentAddPrice;
  }

  public BigDecimal getUserKtmoney() {
    return userKtmoney;
  }

  public void setUserKtmoney(BigDecimal userKtmoney) {
    this.userKtmoney = userKtmoney;
  }

  public String getDefaultPass() {
    return defaultPass;
  }

  public void setDefaultPass(String defaultPass) {
    this.defaultPass = defaultPass;
  }

  public Boolean getAdmin() {
    return admin;
  }

  public void setAdmin(Boolean admin) {
    this.admin = admin;
  }

  public Boolean getCrossRechargeEnabled() {
    return crossRechargeEnabled;
  }

  public void setCrossRechargeEnabled(Boolean crossRechargeEnabled) {
    this.crossRechargeEnabled = crossRechargeEnabled;
  }

  public Boolean getUserHtkhEnabled() {
    return userHtkhEnabled;
  }

  public void setUserHtkhEnabled(Boolean userHtkhEnabled) {
    this.userHtkhEnabled = userHtkhEnabled;
  }

  public Boolean getFlatOpenAllowed() {
    return flatOpenAllowed;
  }

  public void setFlatOpenAllowed(Boolean flatOpenAllowed) {
    this.flatOpenAllowed = flatOpenAllowed;
  }

  public BigDecimal getAgentFlatOpenExtraFee() {
    return agentFlatOpenExtraFee;
  }

  public void setAgentFlatOpenExtraFee(BigDecimal agentFlatOpenExtraFee) {
    this.agentFlatOpenExtraFee = agentFlatOpenExtraFee;
  }

  public BigDecimal getApiKeyOpenFee() {
    return apiKeyOpenFee;
  }

  public void setApiKeyOpenFee(BigDecimal apiKeyOpenFee) {
    this.apiKeyOpenFee = apiKeyOpenFee;
  }
}
