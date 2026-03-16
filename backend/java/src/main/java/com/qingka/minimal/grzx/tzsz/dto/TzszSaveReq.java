package com.qingka.minimal.grzx.tzsz.dto;

import java.math.BigDecimal;
import java.util.Map;

public class TzszSaveReq {
  private Map<String, Integer> channels;
  private Map<String, Integer> events;
  private QuietHours quietHours;
  private Thresholds thresholds;
  private Creds creds;

  public Map<String, Integer> getChannels() {
    return channels;
  }

  public void setChannels(Map<String, Integer> channels) {
    this.channels = channels;
  }

  public Map<String, Integer> getEvents() {
    return events;
  }

  public void setEvents(Map<String, Integer> events) {
    this.events = events;
  }

  public QuietHours getQuietHours() {
    return quietHours;
  }

  public void setQuietHours(QuietHours quietHours) {
    this.quietHours = quietHours;
  }

  public Thresholds getThresholds() {
    return thresholds;
  }

  public void setThresholds(Thresholds thresholds) {
    this.thresholds = thresholds;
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

  public static class Thresholds {
    private BigDecimal yeyzsz;
    private BigDecimal apiyeyzsz;
    private BigDecimal hyyeyzsz;

    public BigDecimal getYeyzsz() {
      return yeyzsz;
    }

    public void setYeyzsz(BigDecimal yeyzsz) {
      this.yeyzsz = yeyzsz;
    }

    public BigDecimal getApiyeyzsz() {
      return apiyeyzsz;
    }

    public void setApiyeyzsz(BigDecimal apiyeyzsz) {
      this.apiyeyzsz = apiyeyzsz;
    }

    public BigDecimal getHyyeyzsz() {
      return hyyeyzsz;
    }

    public void setHyyeyzsz(BigDecimal hyyeyzsz) {
      this.hyyeyzsz = hyyeyzsz;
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
