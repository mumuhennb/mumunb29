package com.qingka.minimal.grzx.czrz.dto;

import java.util.List;

public class CzrzExportReq {
  private String type;
  private String types;
  private String qq;
  private String startTime;
  private String endTime;
  private List<String> dateRange;
  private Integer limit;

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

  public Integer getLimit() {
    return limit;
  }

  public void setLimit(Integer limit) {
    this.limit = limit;
  }
}
