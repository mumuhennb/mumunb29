package com.qingka.minimal.grzx.tzsz.dto;

import java.util.Map;

public class TzszSettingsRes {
  private Map<String, Object> settings;
  private Map<String, String> creds;
  private String hint;

  public Map<String, Object> getSettings() {
    return settings;
  }

  public void setSettings(Map<String, Object> settings) {
    this.settings = settings;
  }

  public Map<String, String> getCreds() {
    return creds;
  }

  public void setCreds(Map<String, String> creds) {
    this.creds = creds;
  }

  public String getHint() {
    return hint;
  }

  public void setHint(String hint) {
    this.hint = hint;
  }
}
