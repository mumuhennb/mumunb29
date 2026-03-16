package com.qingka.minimal.xtgl.sppz.flsz.dto;

import java.util.List;

public class FlszSaveRequest {
  private Integer sort;
  private String name;
  private String status;
  private Integer tjxm;
  private Integer topSort;
  private List<String> tags;
  private Integer uid;

  public Integer getSort() {
    return sort;
  }

  public void setSort(Integer sort) {
    this.sort = sort;
  }

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  public String getStatus() {
    return status;
  }

  public void setStatus(String status) {
    this.status = status;
  }

  public Integer getTjxm() {
    return tjxm;
  }

  public void setTjxm(Integer tjxm) {
    this.tjxm = tjxm;
  }

  public Integer getTopSort() {
    return topSort;
  }

  public void setTopSort(Integer topSort) {
    this.topSort = topSort;
  }

  public List<String> getTags() {
    return tags;
  }

  public void setTags(List<String> tags) {
    this.tags = tags;
  }

  public Integer getUid() {
    return uid;
  }

  public void setUid(Integer uid) {
    this.uid = uid;
  }
}

