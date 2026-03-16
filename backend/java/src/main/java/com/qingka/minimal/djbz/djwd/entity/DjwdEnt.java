package com.qingka.minimal.djbz.djwd.entity;

import java.util.ArrayList;
import java.util.List;

public class DjwdEnt {
  private String code;
  private String title;
  private String categoryCode;
  private String categoryName;
  private String act;
  private String method;
  private String description;
  private String status;
  private String sampleCode;
  private Integer sort;
  private List<DjwdParamEnt> params = new ArrayList<>();

  public String getCode() {
    return code;
  }

  public void setCode(String code) {
    this.code = code;
  }

  public String getTitle() {
    return title;
  }

  public void setTitle(String title) {
    this.title = title;
  }

  public String getCategoryCode() {
    return categoryCode;
  }

  public void setCategoryCode(String categoryCode) {
    this.categoryCode = categoryCode;
  }

  public String getCategoryName() {
    return categoryName;
  }

  public void setCategoryName(String categoryName) {
    this.categoryName = categoryName;
  }

  public String getAct() {
    return act;
  }

  public void setAct(String act) {
    this.act = act;
  }

  public String getMethod() {
    return method;
  }

  public void setMethod(String method) {
    this.method = method;
  }

  public String getDescription() {
    return description;
  }

  public void setDescription(String description) {
    this.description = description;
  }

  public String getStatus() {
    return status;
  }

  public void setStatus(String status) {
    this.status = status;
  }

  public String getSampleCode() {
    return sampleCode;
  }

  public void setSampleCode(String sampleCode) {
    this.sampleCode = sampleCode;
  }

  public Integer getSort() {
    return sort;
  }

  public void setSort(Integer sort) {
    this.sort = sort;
  }

  public List<DjwdParamEnt> getParams() {
    return params;
  }

  public void setParams(List<DjwdParamEnt> params) {
    this.params = params == null ? new ArrayList<>() : params;
  }
}

