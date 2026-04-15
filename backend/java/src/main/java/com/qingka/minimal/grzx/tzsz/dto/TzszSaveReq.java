package com.qingka.minimal.grzx.tzsz.dto;

import java.util.Map;

public class TzszSaveReq {
  private Map<String, Integer> channels;
  private QuietHours quietHours;
  private Creds creds;

  public Map<String, Integer> getChannels() {
    return channels;
  }

  public void setChannels(Map<String, Integer> channels) {
    this.channels = channels;
  }

  public QuietHours getQuietHours() {
    return quietHours;
  }

  public void setQuietHours(QuietHours quietHours) {
    this.quietHours = quietHours;
  }

  public Creds getCreds() {
    return creds;
  }

  public void setCreds(Creds creds) {
    this.creds = creds;
  }

  public static class QuietHours {
    private String start;
    private String end;

    public String getStart() {
      return start;
    }

    public void setStart(String start) {
      this.start = start;
    }

    public String getEnd() {
      return end;
    }

    public void setEnd(String end) {
      this.end = end;
    }
  }

  public static class Creds {
    private String showdoc;
    private String email;
    private String tgBotToken;
    private String tgChatId;

    public String getShowdoc() {
      return showdoc;
    }

    public void setShowdoc(String showdoc) {
      this.showdoc = showdoc;
    }

    public String getEmail() {
      return email;
    }

    public void setEmail(String email) {
      this.email = email;
    }

    public String getTgBotToken() {
      return tgBotToken;
    }

    public void setTgBotToken(String tgBotToken) {
      this.tgBotToken = tgBotToken;
    }

    public String getTgChatId() {
      return tgChatId;
    }

    public void setTgChatId(String tgChatId) {
      this.tgChatId = tgChatId;
    }
  }
}
