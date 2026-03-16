package com.qingka.minimal.grzx.czrz.dto;

import java.util.List;

public class CzrzClearReq {
  private List<Integer> ids;
  private Boolean all;
  private String type;
  private String types;
  private String qq;
  private String startTime;
  private String endTime;
  private List<String> dateRange;

  public List<Integer> getIds() {
    return ids;
  }

  public void setIds(List<Integer> ids) {
    this.ids = ids;
  }

  public Boolean getAll() {
    return all;
  }

  public void setAll(Boolean all) {
    this.all = all;
  }

  public String getType() {
    return type;
  }

  public void setType(String type) {
    this.type = type;
  }

  public String getTypes() {
    return types;
  }

  public void setTypes(String types) {
    this.types = types;
  }

  public String getQq() {
    return qq;
  }

  public void setQq(String qq) {
    this.qq = qq;
  }

  public String getStartTime() {
    return startTime;
  }

  public void setStartTime(String startTime) {
    this.startTime = startTime;
  }

  public String getEndTime() {
    return endTime;
  }

  public void setEndTime(String endTime) {
    this.endTime = endTime;
  }

  public List<String> getDateRange() {
    return dateRange;
  }

  public void setDateRange(List<String> dateRange) {
    this.dateRange = dateRange;
  }
}
