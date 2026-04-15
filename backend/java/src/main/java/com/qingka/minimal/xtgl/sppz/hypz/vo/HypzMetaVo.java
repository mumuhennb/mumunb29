package com.qingka.minimal.xtgl.sppz.hypz.vo;

import java.util.List;
import java.util.Map;

public class HypzMetaVo {
  private List<Map<String, String>> typeOptions;
  private List<Map<String, String>> bizCategoryOptions;
  private Map<String, Integer> bizCategoryStats;
  private Map<String, Integer> typeAuthModes;

  public HypzMetaVo() {
  }

  public HypzMetaVo(
    List<Map<String, String>> typeOptions,
    List<Map<String, String>> bizCategoryOptions,
    Map<String, Integer> bizCategoryStats,
    Map<String, Integer> typeAuthModes
  ) {
    this.typeOptions = typeOptions;
    this.bizCategoryOptions = bizCategoryOptions;
    this.bizCategoryStats = bizCategoryStats;
    this.typeAuthModes = typeAuthModes;
  }

  public List<Map<String, String>> getTypeOptions() {
    return typeOptions;
  }

  public void setTypeOptions(List<Map<String, String>> typeOptions) {
    this.typeOptions = typeOptions;
  }

  public List<Map<String, String>> getBizCategoryOptions() {
    return bizCategoryOptions;
  }

  public void setBizCategoryOptions(List<Map<String, String>> bizCategoryOptions) {
    this.bizCategoryOptions = bizCategoryOptions;
  }

  public Map<String, Integer> getBizCategoryStats() {
    return bizCategoryStats;
  }

  public void setBizCategoryStats(Map<String, Integer> bizCategoryStats) {
    this.bizCategoryStats = bizCategoryStats;
  }

  public Map<String, Integer> getTypeAuthModes() {
    return typeAuthModes;
  }

  public void setTypeAuthModes(Map<String, Integer> typeAuthModes) {
    this.typeAuthModes = typeAuthModes;
  }
}
