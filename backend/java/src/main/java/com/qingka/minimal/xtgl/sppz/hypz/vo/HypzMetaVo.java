package com.qingka.minimal.xtgl.sppz.hypz.vo;

import java.util.List;
import java.util.Map;

public class HypzMetaVo {
  private List<Map<String, String>> typeOptions;
  private Map<String, Integer> typeAuthModes;

  public HypzMetaVo() {
  }

  public HypzMetaVo(List<Map<String, String>> typeOptions, Map<String, Integer> typeAuthModes) {
    this.typeOptions = typeOptions;
    this.typeAuthModes = typeAuthModes;
  }

  public List<Map<String, String>> getTypeOptions() {
    return typeOptions;
  }

  public void setTypeOptions(List<Map<String, String>> typeOptions) {
    this.typeOptions = typeOptions;
  }

  public Map<String, Integer> getTypeAuthModes() {
    return typeAuthModes;
  }

  public void setTypeAuthModes(Map<String, Integer> typeAuthModes) {
    this.typeAuthModes = typeAuthModes;
  }
}
